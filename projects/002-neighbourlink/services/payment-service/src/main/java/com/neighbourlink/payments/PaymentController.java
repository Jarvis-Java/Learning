package com.neighbourlink.payments;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
    private final JdbcTemplate jdbc;
    public PaymentController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @PostMapping("/authorize")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PaymentResponse authorize(@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 150) String key,
                                     @Valid @RequestBody AuthorizeRequest request) {
        UUID id = UUID.randomUUID();
        // ON CONFLICT makes concurrent retries safe; the payload check prevents key reuse for another charge.
        jdbc.update("""
            insert into payment_intent(id,order_id,provider,provider_reference,amount,currency,status,idempotency_key)
            values (?,?, 'SANDBOX', ?, ?, ?, 'AUTHORIZED', ?)
            on conflict (idempotency_key) do nothing
            """, id, request.orderId(), "sbx_" + id, request.amount(), request.currency(), key);
        PaymentResponse response = byIdempotencyKey(key);
        if (!response.orderId().equals(request.orderId())
            || response.amount().compareTo(request.amount()) != 0
            || !response.currency().equals(request.currency())) {
            throw new IllegalArgumentException("Idempotency-Key was already used with a different payment payload");
        }
        return response;
    }

    @GetMapping("/by-order/{orderId}")
    @PreAuthorize("hasAnyRole('COMPENSATION_WORKER', 'PLATFORM_ADMIN', 'SUPPORT_AGENT')")
    public PaymentResponse byOrder(@PathVariable UUID orderId) {
        return jdbc.query("""
            select id,order_id,amount,currency,status,created_at from payment_intent
            where order_id=? order by created_at desc limit 1
            """, (rs, n) -> map(rs), orderId).stream().findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found for order: " + orderId));
    }

    @PostMapping("/{paymentId}/refund")
    @PreAuthorize("hasAnyRole('COMPENSATION_WORKER', 'PLATFORM_ADMIN', 'SUPPORT_AGENT')")
    @Transactional
    public PaymentResponse refund(@PathVariable UUID paymentId) {
        int changed = jdbc.update("update payment_intent set status='REFUNDED' where id=? and status='AUTHORIZED'", paymentId);
        if (changed == 0) {
            PaymentResponse existing = jdbc.query("select id,order_id,amount,currency,status,created_at from payment_intent where id=?",
                (rs, n) -> map(rs), paymentId).stream().findFirst()
                .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Payment not found: " + paymentId));
            if (!"REFUNDED".equals(existing.status())) throw new IllegalStateException("Payment is not refundable in status " + existing.status());
            return existing; // Idempotent refund retry.
        }
        return jdbc.queryForObject("select id,order_id,amount,currency,status,created_at from payment_intent where id=?",
            (rs, n) -> map(rs), paymentId);
    }

    private PaymentResponse byIdempotencyKey(String key) {
        return jdbc.queryForObject("select id,order_id,amount,currency,status,created_at from payment_intent where idempotency_key=?",
            (rs, n) -> map(rs), key);
    }

    private static PaymentResponse map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new PaymentResponse(rs.getObject("id", UUID.class), rs.getObject("order_id", UUID.class),
            rs.getBigDecimal("amount"), rs.getString("currency"), rs.getString("status"),
            rs.getTimestamp("created_at").toInstant());
    }

    public record AuthorizeRequest(@NotNull UUID orderId,
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency) {}
    public record PaymentResponse(UUID paymentId, UUID orderId, BigDecimal amount, String currency,
        String status, Instant createdAt) {}
}
