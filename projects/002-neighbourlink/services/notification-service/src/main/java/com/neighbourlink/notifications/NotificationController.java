package com.neighbourlink.notifications;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    private final JdbcTemplate jdbc;
    public NotificationController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Notification enqueue(@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 150) String key,
                                @Valid @RequestBody Request request) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
            insert into notification(id,recipient_id,channel,event_type,message,status,idempotency_key)
            values (?,?,?,?,?,'QUEUED',?)
            on conflict (idempotency_key) do nothing
            """, id, request.recipientId(), request.channel(), request.eventType(), request.message(), key);
        Notification result = jdbc.queryForObject("select * from notification where idempotency_key=?",
            (rs, n) -> map(rs), key);
        if (!result.recipientId().equals(request.recipientId()) || !result.channel().equals(request.channel())
            || !result.eventType().equals(request.eventType()) || !result.message().equals(request.message())) {
            throw new IllegalArgumentException("Idempotency-Key was already used with a different notification payload");
        }
        return result;
    }

    @GetMapping("/recipients/{recipientId}")
    public List<Notification> list(@PathVariable UUID recipientId, @AuthenticationPrincipal Jwt jwt) {
        if (!recipientId.toString().equals(jwt.getSubject()) && !hasRole(jwt, "PLATFORM_ADMIN") && !hasRole(jwt, "SUPPORT_AGENT")) {
            throw new AccessDeniedException("Notifications belong to another user");
        }
        return jdbc.query("select * from notification where recipient_id=? order by created_at desc limit 100",
            (rs, n) -> map(rs), recipientId);
    }

    private static boolean hasRole(Jwt jwt, String role) {
        java.util.Map<String,Object> access = jwt.getClaim("realm_access");
        return access != null && access.get("roles") instanceof List<?> roles && roles.contains(role);
    }

    private static Notification map(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Notification(rs.getObject("id", UUID.class), rs.getObject("recipient_id", UUID.class),
            rs.getString("channel"), rs.getString("event_type"), rs.getString("message"),
            rs.getString("status"), rs.getTimestamp("created_at").toInstant());
    }

    public record Request(@NotNull UUID recipientId,
        @NotBlank @Pattern(regexp = "IN_APP|EMAIL|SMS") String channel,
        @NotBlank @Size(max = 80) String eventType,
        @NotBlank @Size(max = 1000) String message) {}
    public record Notification(UUID id, UUID recipientId, String channel, String eventType,
        String message, String status, Instant createdAt) {}
}
