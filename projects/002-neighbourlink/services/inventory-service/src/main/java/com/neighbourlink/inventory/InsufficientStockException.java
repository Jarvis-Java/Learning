package com.neighbourlink.inventory;
public class InsufficientStockException extends RuntimeException {
    public InsufficientStockException(String sku) { super("Insufficient available stock for SKU " + sku); }
}
