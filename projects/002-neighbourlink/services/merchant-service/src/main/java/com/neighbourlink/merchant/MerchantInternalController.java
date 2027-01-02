package com.neighbourlink.merchant;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/v1/merchants")
public class MerchantInternalController {
    private final JdbcTemplate jdbc;
    public MerchantInternalController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/stores/{storeId}/owner")
    public StoreOwnership storeOwnership(@PathVariable UUID storeId) {
        return jdbc.queryForObject("""
            select s.id as store_id, s.merchant_id, m.owner_id, m.status as merchant_status, s.active
            from merchant_store s join merchant m on m.id=s.merchant_id where s.id=?
            """, (rs, n) -> new StoreOwnership(rs.getObject("store_id", UUID.class),
                rs.getObject("merchant_id", UUID.class), rs.getObject("owner_id", UUID.class),
                rs.getString("merchant_status"), rs.getBoolean("active")), storeId);
    }

    public record StoreOwnership(UUID storeId, UUID merchantId, UUID ownerId, String merchantStatus, boolean active) {}
}
