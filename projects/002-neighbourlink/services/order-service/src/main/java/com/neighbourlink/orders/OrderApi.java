package com.neighbourlink.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderApi {
    private OrderApi() {}
    public record CreateOrderRequest(@NotNull UUID tenantId, @NotNull UUID customerId,
        @NotNull UUID storeId, @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
        @NotEmpty @Size(max = 50) List<@Valid LineRequest> lines) {}
    public record LineRequest(@NotBlank @Size(max = 100) String sku,
        @NotBlank @Size(max = 180) String productName, @Positive int quantity,
        @NotNull @DecimalMin("0.00") @Digits(integer = 12, fraction = 2) BigDecimal unitPrice) {}
    public record TransitionRequest(@NotNull OrderLifecycle target) {}
    public record OrderResponse(UUID id, UUID customerId, UUID storeId, OrderLifecycle status,
        String currency, BigDecimal totalAmount, Instant createdAt) {
        static OrderResponse from(CustomerOrder order) {
            return new OrderResponse(order.getId(), order.getCustomerId(), order.getStoreId(),
                order.getStatus(), order.getCurrency(), order.getTotalAmount(), order.getCreatedAt());
        }
    }
}
