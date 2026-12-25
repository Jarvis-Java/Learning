package com.neighbourlink.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/checkout/sagas")
public class CheckoutSagaOperationsController {
    private final CheckoutSagaService sagas;
    private final CompensationRetryService retries;
    private final CompensationCompletionService completion;
    private final String inventory;
    private final String payment;
    private final String fulfillment;

    public CheckoutSagaOperationsController(CheckoutSagaService sagas, CompensationRetryService retries,
            CompensationCompletionService completion,
            @Value("${app.services.inventory-url}") String inventory,
            @Value("${app.services.payment-url}") String payment,
            @Value("${app.services.fulfillment-url}") String fulfillment) {
        this.sagas = sagas;
        this.retries = retries;
        this.completion = completion;
        this.inventory = inventory;
        this.payment = payment;
        this.fulfillment = fulfillment;
    }

    @GetMapping("/compensations/summary")
    public CompensationRetryService.QueueSummary compensationQueueSummary(@AuthenticationPrincipal Jwt jwt) {
        requireOperator(jwt);
        return retries.queueSummary();
    }

    @GetMapping("/recovery")
    public List<CheckoutSagaService.SagaRecord> recoveryQueue(
            @RequestParam(defaultValue = "50") int limit, @AuthenticationPrincipal Jwt jwt) {
        requireOperator(jwt);
        return sagas.findRecoveryQueue(limit);
    }

    @GetMapping("/{orderId}/compensations")
    public List<CompensationRetryService.TaskSummary> compensationTasks(
            @PathVariable UUID orderId, @AuthenticationPrincipal Jwt jwt) {
        requireOperator(jwt);
        return retries.listTasks(orderId);
    }

    @PostMapping("/{orderId}/compensations/retry")
    public RetryResponse retryDueCompensations(@PathVariable UUID orderId,
            @Valid @RequestBody(required = false) RetryRequest request,
            @AuthenticationPrincipal Jwt jwt) {
        requireOperator(jwt);
        int limit = request == null ? 10 : request.limit();
        RestClient http = RestClient.builder()
            .requestInterceptor((outbound, body, execution) -> {
                outbound.getHeaders().setBearerAuth(jwt.getTokenValue());
                return execution.execute(outbound, body);
            }).build();

        int completed = 0, failed = 0, skipped = 0;
        List<String> outcomes = new ArrayList<>();
        for (var task : retries.dueTasks(orderId, limit)) {
            if (!retries.claim(task.id(), jwt.getSubject())) {
                skipped++;
                continue;
            }
            try {
                execute(task, http);
                retries.complete(task.id());
                completed++;
                outcomes.add(task.actionType() + "/" + task.dedupeKey() + ": COMPLETED");
            } catch (Exception failure) {
                retries.failed(task.id(), failure.getMessage());
                failed++;
                outcomes.add(task.actionType() + "/" + task.dedupeKey() + ": RETRY_SCHEDULED — " + safeMessage(failure));
            }
        }

        completion.finalizeIfComplete(orderId);
        return new RetryResponse(orderId, completed, failed, skipped, outcomes);
    }

    @GetMapping("/{orderId}/resolution-audit")
    public List<CheckoutSagaService.ResolutionAudit> resolutionAudit(
            @PathVariable UUID orderId, @AuthenticationPrincipal Jwt jwt) {
        requireOperator(jwt);
        return sagas.resolutionAudit(orderId);
    }

    @PostMapping("/{orderId}/resolve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resolve(@PathVariable UUID orderId, @Valid @RequestBody ResolutionRequest request,
                        @AuthenticationPrincipal Jwt jwt) {
        requireOperator(jwt);
        sagas.resolve(orderId, request.resolution(), jwt.getSubject());
    }

    private void execute(CompensationRetryService.Task task, RestClient http) {
        var payload = task.payload();
        switch (task.actionType()) {
            case "PAYMENT_REFUND" -> {
                UUID orderId = UUID.fromString(payload.path("orderId").asText());
                try {
                    Map<?, ?> paymentInfo = http.get().uri(payment + "/api/v1/payments/by-order/{id}", orderId)
                        .retrieve().body(Map.class);
                    if (paymentInfo != null && "AUTHORIZED".equals(paymentInfo.get("status"))) {
                        http.post().uri(payment + "/api/v1/payments/{id}/refund", paymentInfo.get("paymentId"))
                            .retrieve().toBodilessEntity();
                    } else if (paymentInfo != null && !"REFUNDED".equals(paymentInfo.get("status"))) {
                        throw new IllegalStateException("Payment is not in a refundable state: " + paymentInfo.get("status"));
                    }
                } catch (HttpClientErrorException.NotFound absent) {
                    // No payment intent exists; the refund action is already satisfied.
                }
            }
            case "FULFILLMENT_CANCEL" -> {
                UUID orderId = UUID.fromString(payload.path("orderId").asText());
                try {
                    Map<?, ?> job = http.get().uri(fulfillment + "/internal/v1/fulfillment/jobs/by-order/{id}", orderId)
                        .retrieve().body(Map.class);
                    if (job != null && job.get("id") != null && !"CANCELLED".equals(job.get("status"))) {
                        http.post().uri(fulfillment + "/api/v1/fulfillment/jobs/{id}/status", job.get("id"))
                            .body(Map.of("status", "CANCELLED")).retrieve().toBodilessEntity();
                    }
                } catch (HttpClientErrorException.NotFound absent) {
                    // No delivery job exists; cancellation is already satisfied.
                }
            }
            case "INVENTORY_RELEASE" -> {
                UUID storeId = UUID.fromString(payload.path("storeId").asText());
                UUID orderId = UUID.fromString(payload.path("orderId").asText());
                String sku = payload.path("sku").asText();
                int quantity = payload.path("quantity").asInt();
                try {
                    http.method(HttpMethod.DELETE)
                        .uri(inventory + "/api/v1/inventory/stores/{store}/skus/{sku}/reservations", storeId, sku)
                        .body(Map.of("quantity", quantity, "orderId", orderId))
                        .retrieve().toBodilessEntity();
                } catch (HttpClientErrorException.NotFound absent) {
                    // Reservation does not exist or is already released.
                }
            }
            default -> throw new IllegalArgumentException("Unsupported compensation action: " + task.actionType());
        }
    }

    private static String safeMessage(Exception failure) {
        String message = failure.getMessage();
        if (message == null) return failure.getClass().getSimpleName();
        return message.length() > 300 ? message.substring(0, 300) : message;
    }

    private static void requireOperator(Jwt jwt) {
        if (jwt == null) throw new AccessDeniedException("Authenticated operator identity is required");
        Map<String, Object> access = jwt.getClaim("realm_access");
        Object rolesValue = access == null ? null : access.get("roles");
        boolean allowed = rolesValue instanceof List<?> roles
            && (roles.contains("PLATFORM_ADMIN") || roles.contains("SUPPORT_AGENT"));
        if (!allowed) throw new AccessDeniedException("Only platform administrators or support agents may operate saga recovery");
    }

    public record RetryRequest(@Min(1) @Max(50) int limit) {}
    public record RetryResponse(UUID orderId, int completed, int failed, int skipped, List<String> outcomes) {}
    public record ResolutionRequest(@NotBlank @Size(max = 2000) String resolution) {}
}
