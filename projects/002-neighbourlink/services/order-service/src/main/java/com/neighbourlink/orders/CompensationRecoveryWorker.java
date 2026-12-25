package com.neighbourlink.orders;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class CompensationRecoveryWorker {
    private final CompensationRetryService retries;
    private final CompensationCompletionService completion;
    private final CompensationWorkerTokenClient tokens;
    private final String inventory;
    private final String payment;
    private final String fulfillment;
    private final boolean enabled;
    private final int batchSize;

    public CompensationRecoveryWorker(CompensationRetryService retries, CompensationCompletionService completion,
            CompensationWorkerTokenClient tokens,
            @Value("${app.services.inventory-url}") String inventory,
            @Value("${app.services.payment-url}") String payment,
            @Value("${app.services.fulfillment-url}") String fulfillment,
            @Value("${app.saga.worker.enabled:false}") boolean enabled,
            @Value("${app.saga.worker.batch-size:20}") int batchSize) {
        this.retries = retries;
        this.completion = completion;
        this.tokens = tokens;
        this.inventory = inventory;
        this.payment = payment;
        this.fulfillment = fulfillment;
        this.enabled = enabled;
        this.batchSize = Math.max(1, Math.min(batchSize, 100));
    }

    @Scheduled(fixedDelayString = "${app.saga.worker.poll-interval-ms:15000}")
    public void poll() {
        if (!enabled || !tokens.configured()) return;
        String token = tokens.accessToken();
        RestClient http = RestClient.builder().requestInterceptor((request, body, execution) -> {
            request.getHeaders().setBearerAuth(token);
            return execution.execute(request, body);
        }).build();

        for (var task : retries.dueTasksForWorker(batchSize)) {
            if (!retries.claim(task.id(), "compensation-worker")) continue;
            try {
                execute(task, http);
                retries.complete(task.id());
                completion.finalizeIfComplete(task.orderId());
            } catch (Exception failure) {
                retries.failed(task.id(), failure.getMessage());
            }
        }
    }

    private void execute(CompensationRetryService.Task task, RestClient http) {
        var payload = task.payload();
        switch (task.actionType()) {
            case "PAYMENT_REFUND" -> {
                var orderId = payload.path("orderId").asText();
                try {
                    Map<?, ?> info = http.get().uri(payment + "/api/v1/payments/by-order/{id}", orderId).retrieve().body(Map.class);
                    if (info != null && "AUTHORIZED".equals(info.get("status")))
                        http.post().uri(payment + "/api/v1/payments/{id}/refund", info.get("paymentId")).retrieve().toBodilessEntity();
                    else if (info != null && !"REFUNDED".equals(info.get("status")))
                        throw new IllegalStateException("Payment cannot be refunded in status " + info.get("status"));
                } catch (HttpClientErrorException.NotFound absent) { /* No payment intent to refund. */ }
            }
            case "FULFILLMENT_CANCEL" -> {
                try {
                    Map<?, ?> job = http.get().uri(fulfillment + "/internal/v1/fulfillment/jobs/by-order/{id}",
                        payload.path("orderId").asText()).retrieve().body(Map.class);
                    if (job != null && job.get("id") != null && !"CANCELLED".equals(job.get("status")))
                        http.post().uri(fulfillment + "/api/v1/fulfillment/jobs/{id}/status", job.get("id"))
                            .body(Map.of("status", "CANCELLED")).retrieve().toBodilessEntity();
                } catch (HttpClientErrorException.NotFound absent) { /* No job to cancel. */ }
            }
            case "INVENTORY_RELEASE" -> {
                try {
                    http.method(HttpMethod.DELETE)
                        .uri(inventory + "/api/v1/inventory/stores/{store}/skus/{sku}/reservations",
                            payload.path("storeId").asText(), payload.path("sku").asText())
                        .body(Map.of("quantity", payload.path("quantity").asInt(),
                            "orderId", payload.path("orderId").asText()))
                        .retrieve().toBodilessEntity();
                } catch (HttpClientErrorException.NotFound absent) { /* No reservation to release. */ }
            }
            default -> throw new IllegalArgumentException("Unsupported compensation action: " + task.actionType());
        }
    }
}
