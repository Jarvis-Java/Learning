package com.neighbourlink.inventory;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "inventory_balance", uniqueConstraints = @UniqueConstraint(columnNames = {"store_id", "sku"}))
public class InventoryBalance {
    @Id private UUID id;
    @Column(name="merchant_id", nullable=false) private UUID merchantId;
    @Column(name="store_id", nullable=false) private UUID storeId;
    @Column(nullable=false) private String sku;
    @Column(name="on_hand", nullable=false) private long onHand;
    @Column(nullable=false) private long reserved;
    @Version private long version;

    protected InventoryBalance() {}
    public UUID getId(){ return id; }
    public long getAvailable(){ return onHand - reserved; }
    public long getOnHand(){ return onHand; }
    public long getReserved(){ return reserved; }
    public String getSku(){ return sku; }

    public void reserve(long quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Reservation quantity must be positive");
        if (getAvailable() < quantity) throw new InsufficientStockException(sku);
        reserved += quantity;
    }
    public void release(long quantity) {
        if (quantity <= 0 || reserved < quantity) throw new IllegalArgumentException("Invalid reservation release");
        reserved -= quantity;
    }
    public void adjustOnHand(long delta) {
        final long next;
        try { next = Math.addExact(onHand, delta); }
        catch (ArithmeticException overflow) { throw new IllegalArgumentException("Stock adjustment exceeds supported quantity", overflow); }
        if (next < reserved || next < 0) throw new IllegalArgumentException("Adjustment would make available stock negative");
        onHand = next;
    }
}
