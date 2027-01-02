package com.amit.projects.inventory.product;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products", uniqueConstraints = @UniqueConstraint(name = "uk_product_sku", columnNames = "sku"))
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 64) private String sku;
    @Column(nullable = false, length = 160) private String name;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal price;
    @Column(nullable = false) private int quantity;
    @Column(nullable = false) private int reorderLevel;
    protected Product() {}
    public Product(String sku, String name, BigDecimal price, int quantity, int reorderLevel) {
        this.sku = sku; this.name = name; this.price = price; this.quantity = quantity; this.reorderLevel = reorderLevel;
    }
    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public BigDecimal getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public int getReorderLevel() { return reorderLevel; }
    public void update(String name, BigDecimal price, int reorderLevel) { this.name=name; this.price=price; this.reorderLevel=reorderLevel; }
    public void adjustStock(int delta) { if (quantity + delta < 0) throw new IllegalArgumentException("Stock cannot become negative"); quantity += delta; }
}
