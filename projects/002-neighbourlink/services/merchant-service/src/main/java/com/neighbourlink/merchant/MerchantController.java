package com.neighbourlink.merchant;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/merchants")
public class MerchantController {
    private final JdbcTemplate jdbc;
    public MerchantController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Merchant onboard(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody Onboard request) {
        UUID id = UUID.randomUUID();
        UUID ownerId = subjectId(jwt);
        jdbc.update("insert into merchant(id,owner_id,business_name,phone) values(?,?,?,?)",
            id, ownerId, request.businessName(), request.phone());
        return new Merchant(id, ownerId, request.businessName(), request.phone(), "PENDING_REVIEW");
    }

    @GetMapping("/{id}")
    public Merchant get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        Merchant merchant = merchant(id);
        requireOwnerOrAdmin(merchant, jwt);
        return merchant;
    }

    @GetMapping("/{id}/stores")
    public List<Store> stores(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        Merchant merchant = merchant(id);
        requireOwnerOrAdmin(merchant, jwt);
        return jdbc.query("select id,merchant_id,name,address,latitude,longitude,active from merchant_store where merchant_id=? order by name",
            (rs, n) -> new Store(rs.getObject("id", UUID.class), rs.getObject("merchant_id", UUID.class),
                rs.getString("name"), rs.getString("address"), rs.getDouble("latitude"),
                rs.getDouble("longitude"), rs.getBoolean("active")), id);
    }

    @PostMapping("/{id}/stores")
    @ResponseStatus(HttpStatus.CREATED)
    public Store addStore(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt,
                          @Valid @RequestBody StoreRequest request) {
        Merchant merchant = merchant(id);
        requireOwnerOrAdmin(merchant, jwt);
        if (!"ACTIVE".equals(merchant.status())) throw new IllegalStateException("Only an approved merchant can add stores");
        UUID storeId = UUID.randomUUID();
        jdbc.update("insert into merchant_store(id,merchant_id,name,address,latitude,longitude) values(?,?,?,?,?,?)",
            storeId, id, request.name(), request.address(), request.latitude(), request.longitude());
        return new Store(storeId, id, request.name(), request.address(), request.latitude(), request.longitude(), true);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public Merchant updateStatus(@PathVariable UUID id, @Valid @RequestBody StatusRequest request) {
        if (!List.of("ACTIVE", "REJECTED").contains(request.status())) {
            throw new IllegalArgumentException("Merchant status must be ACTIVE or REJECTED");
        }
        int changed = jdbc.update("update merchant set status=? where id=? and status='PENDING_REVIEW'", request.status(), id);
        if (changed == 0) {
            Merchant current = merchant(id);
            if (!current.status().equals(request.status())) throw new IllegalStateException("Merchant is not pending review");
            return current;
        }
        return merchant(id);
    }

    private Merchant merchant(UUID id) {
        return jdbc.queryForObject("select id,owner_id,business_name,phone,status from merchant where id=?",
            (rs, n) -> new Merchant(rs.getObject("id", UUID.class), rs.getObject("owner_id", UUID.class),
                rs.getString("business_name"), rs.getString("phone"), rs.getString("status")), id);
    }

    private static UUID subjectId(Jwt jwt) {
        try { return UUID.fromString(jwt.getSubject()); }
        catch (RuntimeException invalid) { throw new AccessDeniedException("Identity subject is not a valid platform user ID"); }
    }

    private static void requireOwnerOrAdmin(Merchant merchant, Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        boolean admin = realmAccess != null && realmAccess.get("roles") instanceof List<?> roles
            && roles.contains("PLATFORM_ADMIN");
        if (!admin && !merchant.ownerId().equals(subjectId(jwt))) throw new AccessDeniedException("Merchant ownership is required");
    }

    public record Onboard(@NotBlank String businessName, @NotBlank @Pattern(regexp="\\+?[0-9 -]{7,20}") String phone) {}
    public record StoreRequest(@NotBlank String name, @NotBlank String address,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude) {}
    public record StatusRequest(@NotBlank String status) {}
    public record Merchant(UUID id, UUID ownerId, String businessName, String phone, String status) {}
    public record Store(UUID id, UUID merchantId, String name, String address, Double latitude,
        Double longitude, boolean active) {}
}
