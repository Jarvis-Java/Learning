package com.neighbourlink.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.core.ParameterizedTypeReference;

import java.math.BigDecimal;
import java.util.*;

@RestController
@RequestMapping("/api/v1/checkout")
public class CheckoutController {
    private final OrderApplicationService orders;
    private final OrderRepository repository;
    private final OrderLineRepository lines;
    private final CheckoutSagaService sagas;
    private final CompensationRetryService compensationRetries;
    private final RestClient http;
    private final String inventory;
    private final String payment;
    private final String fulfillment;
    private final String notification;
    private final String catalog;
    private final String discovery;

    public CheckoutController(OrderApplicationService orders, OrderRepository repository, OrderLineRepository lines, CheckoutSagaService sagas, CompensationRetryService compensationRetries,
        @Value("${app.services.inventory-url}") String inventory,
        @Value("${app.services.payment-url}") String payment,
        @Value("${app.services.fulfillment-url}") String fulfillment,
        @Value("${app.services.notification-url}") String notification,
        @Value("${app.services.catalog-url}") String catalog,
        @Value("${app.services.discovery-url}") String discovery) {
        this.orders = orders;
        this.repository = repository;
        this.lines = lines;
        this.sagas = sagas;
        this.compensationRetries = compensationRetries;
        this.inventory = inventory;
        this.payment = payment;
        this.fulfillment = fulfillment;
        this.notification = notification;
        this.catalog = catalog;
        this.discovery = discovery;
        this.http = RestClient.builder().requestInterceptor((request, body, execution) -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
                request.getHeaders().setBearerAuth(jwtAuthentication.getToken().getTokenValue());
            }
            return execution.execute(request, body);
        }).build();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public CheckoutResponse checkout(@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 150) String key,
                                     @Valid @RequestBody CheckoutRequest request,
                                     @AuthenticationPrincipal Jwt jwt) {
        UUID customerId;
        UUID tenantId;
        try {
            customerId = UUID.fromString(jwt.getSubject());
            tenantId = UUID.fromString(jwt.getClaimAsString("tenant_id"));
        } catch (RuntimeException invalidIdentity) {
            throw new org.springframework.security.access.AccessDeniedException("A valid customer and tenant identity are required");
        }

        if (request.lines().stream().map(CheckoutLine::sku).distinct().count() != request.lines().size()) {
            throw new IllegalArgumentException("Each SKU may appear only once in a checkout request");
        }

        StoreDetail store = http.get().uri(discovery + "/api/v1/discovery/stores/{id}", request.storeId())
            .retrieve().body(StoreDetail.class);
        if (store == null) throw new IllegalArgumentException("Store could not be resolved");

        List<CatalogProduct> products = http.get()
            .uri(catalog + "/api/v1/catalog/stores/{storeId}/products", request.storeId())
            .retrieve().body(new ParameterizedTypeReference<>() {});
        if (products == null) products = List.of();
        Map<String, CatalogProduct> bySku = new HashMap<>();
        for (CatalogProduct product : products) bySku.put(product.sku(), product);

        List<OrderApi.LineRequest> canonicalLines = new ArrayList<>();
        String currency = null;
        for (CheckoutLine line : request.lines()) {
            CatalogProduct product = bySku.get(line.sku());
            if (product == null || !product.active()) throw new IllegalArgumentException("Product is unavailable: " + line.sku());
            if (currency == null) currency = product.currency();
            if (!currency.equals(product.currency())) throw new IllegalArgumentException("A checkout cannot mix currencies");
            canonicalLines.add(new OrderApi.LineRequest(product.sku(), product.name(), line.quantity(), product.price()));
        }

        OrderApi.CreateOrderRequest orderRequest = new OrderApi.CreateOrderRequest(
            tenantId, customerId, request.storeId(), currency, canonicalLines);
        var order = orders.create(orderRequest, key);
        if (order.getStatus() != OrderLifecycle.PENDING) return response(order.getId(), "ALREADY_PROCESSED");

        sagas.start(order.getId(), tenantId, customerId);
        UUID fulfillmentJobId = null;
        String activeStep = null;
        try {
            int inventoryIndex = 0;
            for (var line : orderRequest.lines()) {
                String step = "INVENTORY_RESERVATION_" + (++inventoryIndex);
                String stepKey = "order-" + order.getId() + "-inventory-" + line.sku();
                activeStep = step;
                sagas.stepStarted(order.getId(), step, stepKey);
                http.post().uri(inventory + "/api/v1/inventory/stores/{store}/skus/{sku}/reservations", orderRequest.storeId(), line.sku())
                    .body(Map.of("quantity", line.quantity(), "orderId", order.getId())).retrieve().toBodilessEntity();
                sagas.stepSucceeded(order.getId(), step);
                activeStep = null;
            }
            orders.transition(order.getId(), OrderLifecycle.INVENTORY_RESERVED);
            activeStep = "PAYMENT_AUTHORIZATION";
            sagas.stepStarted(order.getId(), "PAYMENT_AUTHORIZATION", "order-" + order.getId() + "-payment");
            http.post().uri(payment + "/api/v1/payments/authorize")
                .header("Idempotency-Key", "order-" + order.getId() + "-payment")
                .body(Map.of("orderId", order.getId(), "amount", order.getTotalAmount(), "currency", order.getCurrency()))
                .retrieve().toBodilessEntity();
            sagas.stepSucceeded(order.getId(), "PAYMENT_AUTHORIZATION");
            activeStep = null;
            orders.transition(order.getId(), OrderLifecycle.PAYMENT_AUTHORIZED);
            activeStep = "FULFILLMENT_CREATION";
            sagas.stepStarted(order.getId(), "FULFILLMENT_CREATION", "order-" + order.getId() + "-fulfillment");
            Map<?, ?> fulfillmentResult = http.post().uri(fulfillment + "/api/v1/fulfillment/jobs")
                .body(Map.of("orderId", order.getId(), "merchantId", store.merchantId(),
                    "dropLatitude", request.dropLatitude(), "dropLongitude", request.dropLongitude()))
                .retrieve().body(Map.class);
            if (fulfillmentResult != null && fulfillmentResult.get("id") != null)
                fulfillmentJobId = UUID.fromString(fulfillmentResult.get("id").toString());
            sagas.stepSucceeded(order.getId(), "FULFILLMENT_CREATION");
            activeStep = null;
            activeStep = "NOTIFICATION_ENQUEUE";
            sagas.stepStarted(order.getId(), "NOTIFICATION_ENQUEUE", "order-" + order.getId() + "-notification");
            http.post().uri(notification + "/api/v1/notifications")
                .header("Idempotency-Key", "order-" + order.getId() + "-notification")
                .body(Map.of("recipientId", customerId, "channel", "IN_APP", "eventType", "ORDER_CONFIRMED",
                    "message", "Your order " + order.getId() + " has been placed and payment authorized."))
                .retrieve().toBodilessEntity();
            sagas.stepSucceeded(order.getId(), "NOTIFICATION_ENQUEUE");
            activeStep = null;
            sagas.complete(order.getId());
            return response(order.getId(), "PAYMENT_AUTHORIZED");
        } catch (Exception failure) {
            if (activeStep != null) sagas.stepFailed(order.getId(), activeStep, failure);
            sagas.compensationRequired(order.getId(), failure.getMessage());
            boolean compensationSucceeded = true;
            try {
                Map<?, ?> paymentInfo = http.get().uri(payment + "/api/v1/payments/by-order/{id}", order.getId()).retrieve().body(Map.class);
                if (paymentInfo != null && "AUTHORIZED".equals(paymentInfo.get("status")))
                    http.post().uri(payment + "/api/v1/payments/{id}/refund", paymentInfo.get("paymentId")).retrieve().toBodilessEntity();
            } catch (org.springframework.web.client.HttpClientErrorException.NotFound absent) {
                // No payment intent was created.
            } catch (Exception compensationFailure) {
                compensationSucceeded = false;
                compensationRetries.enqueue(order.getId(), "PAYMENT_REFUND", "order-" + order.getId(),
                    Map.of("orderId", order.getId().toString()));
            }
            try {
                Map<?, ?> job = fulfillmentJobId == null
                    ? http.get().uri(fulfillment + "/internal/v1/fulfillment/jobs/by-order/{orderId}", order.getId()).retrieve().body(Map.class)
                    : Map.of("id", fulfillmentJobId);
                if (job != null && job.get("id") != null) http.post()
                    .uri(fulfillment + "/api/v1/fulfillment/jobs/{id}/status", job.get("id"))
                    .body(Map.of("status", "CANCELLED")).retrieve().toBodilessEntity();
            } catch (org.springframework.web.client.HttpClientErrorException.NotFound absent) {
                // No fulfillment job was created.
            } catch (Exception compensationFailure) {
                compensationSucceeded = false;
                compensationRetries.enqueue(order.getId(), "FULFILLMENT_CANCEL", "order-" + order.getId(),
                    Map.of("orderId", order.getId().toString()));
            }
            // Attempt release for every requested line, not only calls whose HTTP response arrived.
            // This handles a reservation that committed remotely but whose response timed out.
            for (var line : orderRequest.lines()) {
                try { http.method(org.springframework.http.HttpMethod.DELETE)
                    .uri(inventory + "/api/v1/inventory/stores/{store}/skus/{sku}/reservations", orderRequest.storeId(), line.sku())
                    .body(Map.of("quantity", line.quantity(), "orderId", order.getId())).retrieve().toBodilessEntity(); }
                catch (org.springframework.web.client.HttpClientErrorException.NotFound absent) {
                    // The reservation did not commit.
                } catch (Exception compensationFailure) {
                    compensationSucceeded = false;
                    compensationRetries.enqueue(order.getId(), "INVENTORY_RELEASE", line.sku(),
                        Map.of("orderId", order.getId().toString(), "storeId", orderRequest.storeId().toString(),
                            "sku", line.sku(), "quantity", line.quantity()));
                }
            }
            try {
                var current = repository.findById(order.getId()).orElseThrow();
                if (current.getStatus() == OrderLifecycle.PENDING) orders.transition(order.getId(), OrderLifecycle.FAILED);
                else if (current.getStatus() == OrderLifecycle.INVENTORY_RESERVED || current.getStatus() == OrderLifecycle.PAYMENT_AUTHORIZED) {
                    orders.transition(order.getId(), OrderLifecycle.COMPENSATION_REQUIRED);
                    if (compensationSucceeded) orders.transition(order.getId(), OrderLifecycle.CANCELLED);
                }
            } catch (Exception ignored) { }
            if (compensationSucceeded) sagas.compensated(order.getId());
            else sagas.recoveryRequired(order.getId(), failure.getMessage());
            throw new IllegalStateException(compensationSucceeded
                ? "Checkout failed; compensation completed and order cancelled."
                : "Checkout failed; compensation requires manual reconciliation.", failure);
        }
    }

    private CheckoutResponse response(UUID id, String message) {
        var order = repository.findById(id).orElseThrow();
        return new CheckoutResponse(OrderApi.OrderResponse.from(order), message);
    }

    public record CheckoutRequest(@NotNull UUID storeId, @NotEmpty @Size(max = 50) List<@Valid CheckoutLine> lines,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double dropLatitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double dropLongitude) {}
    public record CheckoutLine(@NotBlank @Size(max = 100) String sku, @Positive int quantity) {}
    public record CheckoutResponse(OrderApi.OrderResponse order, String result) {}
    public record StoreDetail(UUID id, UUID merchantId, String name, String category, String address,
        double latitude, double longitude) {}
    public record CatalogProduct(UUID id, UUID storeId, String sku, String name, String description,
        String category, BigDecimal price, String currency, boolean active) {}
}
