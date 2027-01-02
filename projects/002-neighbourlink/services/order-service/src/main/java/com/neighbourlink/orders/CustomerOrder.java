package com.neighbourlink.orders;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "customer_order")
public class CustomerOrder {
    @Id private UUID id;
    @Column(name = "tenant_id", nullable = false) private UUID tenantId;
    @Column(name = "customer_id", nullable = false) private UUID customerId;
    @Column(name = "store_id", nullable = false) private UUID storeId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private OrderLifecycle status;
    @Column(nullable = false, length = 3) private String currency;
    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2) private BigDecimal totalAmount;
    @Column(name = "idempotency_key", nullable = false, unique = true, length = 150) private String idempotencyKey;
    @Version private long version;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected CustomerOrder() {}
    public CustomerOrder(UUID tenantId, UUID customerId, UUID storeId, String currency,
                         BigDecimal totalAmount, String idempotencyKey) {
        this.id = UUID.randomUUID(); this.tenantId = tenantId; this.customerId = customerId;
        this.storeId = storeId; this.currency = currency; this.totalAmount = totalAmount;
        this.idempotencyKey = idempotencyKey; this.status = OrderLifecycle.PENDING;
        this.createdAt = Instant.now(); this.updatedAt = this.createdAt;
    }
    public void transitionTo(OrderLifecycle next) {
        if (!status.canTransitionTo(next)) throw new IllegalOrderTransitionException(status, next);
        status = next; updatedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getTenantId() { return tenantId; }
    public UUID getCustomerId() { return customerId; }
    public UUID getStoreId() { return storeId; }
    public OrderLifecycle getStatus() { return status; }
    public String getCurrency() { return currency; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
}
