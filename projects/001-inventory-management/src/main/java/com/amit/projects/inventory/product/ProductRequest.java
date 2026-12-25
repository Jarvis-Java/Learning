package com.amit.projects.inventory.product;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductRequest(@NotBlank @Size(max=64) String sku, @NotBlank @Size(max=160) String name,
 @NotNull @DecimalMin("0.01") BigDecimal price, @Min(0) int quantity, @Min(0) int reorderLevel) {}
