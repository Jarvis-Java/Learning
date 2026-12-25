package com.amit.projects.inventory.product;

import java.math.BigDecimal;

public record ProductResponse(Long id, String sku, String name, BigDecimal price, int quantity, int reorderLevel, boolean lowStock) {
    static ProductResponse from(Product p) { return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getPrice(), p.getQuantity(), p.getReorderLevel(), p.getQuantity() <= p.getReorderLevel()); }
}
