package com.neighbourlink.catalog;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/catalog")
public class CatalogController {
    private final JdbcTemplate jdbc;
    private final RestClient merchantClient;
    private final String merchantUrl;

    public CatalogController(JdbcTemplate jdbc, @Value("${app.services.merchant-url}") String merchantUrl) {
        this.jdbc = jdbc;
        this.merchantUrl = merchantUrl;
        this.merchantClient = RestClient.builder().build();
    }

    @GetMapping("/stores/{storeId}/products")
    public List<Product> list(@PathVariable UUID storeId,
        @RequestParam(required = false) String category,
        @RequestParam(defaultValue = "50") @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(100) int limit,
        @RequestParam(defaultValue = "0") @jakarta.validation.constraints.Min(0) int offset) {
        if (category == null || category.isBlank()) {
            return jdbc.query("select * from catalog_product where store_id=? and active=true order by name limit ? offset ?",
                (rs, n) -> map(rs), storeId, limit, offset);
        }
        return jdbc.query("select * from catalog_product where store_id=? and active=true and lower(category)=lower(?) order by name limit ? offset ?",
            (rs, n) -> map(rs), storeId, category, limit, offset);
    }

    @PostMapping("/stores/{storeId}/products")
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@PathVariable UUID storeId, @Valid @RequestBody CreateProduct request,
                          @AuthenticationPrincipal Jwt jwt) {
        requireStoreOwner(storeId, jwt);
        UUID id = UUID.randomUUID();
        jdbc.update("insert into catalog_product(id,store_id,sku,name,description,category,price,currency) values(?,?,?,?,?,?,?,?)",
            id, storeId, request.sku(), request.name(), request.description(), request.category(), request.price(), request.currency());
        return get(id);
    }

    @PutMapping("/stores/{storeId}/products/{productId}")
    public Product update(@PathVariable UUID storeId, @PathVariable UUID productId,
                          @Valid @RequestBody CreateProduct request, @AuthenticationPrincipal Jwt jwt) {
        requireStoreOwner(storeId, jwt);
        int changed = jdbc.update("""
            update catalog_product set sku=?,name=?,description=?,category=?,price=?,currency=?
            where id=? and store_id=? and active=true
            """, request.sku(), request.name(), request.description(), request.category(),
            request.price(), request.currency(), productId, storeId);
        if (changed == 0) throw new EntityNotFoundException("Active product not found");
        return get(productId);
    }

    @DeleteMapping("/stores/{storeId}/products/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable UUID storeId, @PathVariable UUID productId, @AuthenticationPrincipal Jwt jwt) {
        requireStoreOwner(storeId, jwt);
        int changed = jdbc.update("update catalog_product set active=false where id=? and store_id=? and active=true", productId, storeId);
        if (changed == 0) throw new EntityNotFoundException("Active product not found");
    }

    private void requireStoreOwner(UUID storeId, Jwt jwt) {
        Map<String,Object> realmAccess = jwt.getClaim("realm_access");
        boolean admin = realmAccess != null && realmAccess.get("roles") instanceof List<?> roles && roles.contains("PLATFORM_ADMIN");
        if (admin) return;
        MerchantStoreOwnership ownership = merchantClient.get()
            .uri(merchantUrl + "/internal/v1/merchants/stores/{storeId}/owner", storeId)
            .header("Authorization", "Bearer " + jwt.getTokenValue())
            .retrieve().body(MerchantStoreOwnership.class);
        if (ownership == null || !ownership.active() || !"ACTIVE".equals(ownership.merchantStatus()))
            throw new AccessDeniedException("Store is inactive or merchant is not approved");
        if (!ownership.ownerId().toString().equals(jwt.getSubject()))
            throw new AccessDeniedException("Only the merchant owner can manage this catalogue");
    }

    private Product get(UUID id) {
        return jdbc.queryForObject("select * from catalog_product where id=?", (rs, n) -> map(rs), id);
    }

    private static Product map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Product(rs.getObject("id", UUID.class), rs.getObject("store_id", UUID.class),
            rs.getString("sku"), rs.getString("name"), rs.getString("description"), rs.getString("category"),
            rs.getBigDecimal("price"), rs.getString("currency"), rs.getBoolean("active"));
    }

    public record CreateProduct(@NotBlank @Size(max = 100) String sku, @NotBlank @Size(max = 180) String name,
        @Size(max = 1000) String description, @NotBlank @Size(max = 80) String category,
        @NotNull @DecimalMin("0.01") BigDecimal price, @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}
    public record Product(UUID id, UUID storeId, String sku, String name, String description,
        String category, BigDecimal price, String currency, boolean active) {}
    public record MerchantStoreOwnership(UUID storeId, UUID merchantId, UUID ownerId,
        String merchantStatus, boolean active) {}
}
