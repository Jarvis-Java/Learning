package com.neighbourlink.orders;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "order_line")
public class OrderLine {
    @Id private UUID id;
    @Column(name = "order_id", nullable = false) private UUID orderId;
    @Column(nullable = false, length = 100) private String sku;
    @Column(name = "product_name_snapshot", nullable = false, length = 180) private String productNameSnapshot;
    @Column(nullable = false) private int quantity;
    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2) private BigDecimal unitPrice;
    public String getSku(){return sku;} public String getProductName(){return productNameSnapshot;} public int getQuantity(){return quantity;} public BigDecimal getUnitPrice(){return unitPrice;}
    protected OrderLine() {}
    public OrderLine(UUID orderId, String sku, String productName, int quantity, BigDecimal unitPrice) {
        this.id = UUID.randomUUID(); this.orderId = orderId; this.sku = sku;
        this.productNameSnapshot = productName; this.quantity = quantity; this.unitPrice = unitPrice;
    }
}
