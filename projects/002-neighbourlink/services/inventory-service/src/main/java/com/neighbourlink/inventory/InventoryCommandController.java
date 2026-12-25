package com.neighbourlink.inventory;

import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryCommandController {
    private final InventoryCommandService service;
    public InventoryCommandController(InventoryCommandService service) { this.service = service; }

    @PostMapping("/stores/{storeId}/skus/{sku}/reservations")
    public InventoryBalance reserve(@PathVariable UUID storeId, @PathVariable String sku,
                                    @RequestBody @Valid QuantityRequest request) {
        return service.reserve(storeId, sku, request.quantity(), request.orderId());
    }

    @DeleteMapping("/stores/{storeId}/skus/{sku}/reservations")
    @PreAuthorize("hasAnyRole('COMPENSATION_WORKER', 'PLATFORM_ADMIN', 'SUPPORT_AGENT')")
    public InventoryBalance release(@PathVariable UUID storeId, @PathVariable String sku,
                                    @RequestBody @Valid QuantityRequest request) {
        return service.release(storeId, sku, request.quantity(), request.orderId());
    }

    @PostMapping("/stores/{storeId}/skus/{sku}/adjustments")
    public InventoryBalance adjust(@PathVariable UUID storeId, @PathVariable String sku,
        @RequestHeader("Idempotency-Key") String key, @RequestBody @Valid AdjustmentRequest request,
        @AuthenticationPrincipal Jwt jwt) {
        return service.adjust(storeId, sku, request.delta(), key, UUID.fromString(jwt.getSubject()));
    }

    public record QuantityRequest(@Positive long quantity, @jakarta.validation.constraints.NotNull UUID orderId) {}
    public record AdjustmentRequest(@jakarta.validation.constraints.NotNull @jakarta.validation.constraints.Min(-1000000) @jakarta.validation.constraints.Max(1000000) Long delta) {}
}
