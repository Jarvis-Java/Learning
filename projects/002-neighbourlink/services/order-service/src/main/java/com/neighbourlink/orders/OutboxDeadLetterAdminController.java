package com.neighbourlink.orders;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/internal/admin/outbox/dead-letters")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class OutboxDeadLetterAdminController {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;

    public OutboxDeadLetterAdminController(JdbcTemplate jdbc, TransactionTemplate transactions) {
        this.jdbc = jdbc;
        this.transactions = transactions;
    }

    @GetMapping
    public List<DeadLetterView> list(@RequestParam(defaultValue = "50") int limit) {
        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and 100");
        }
        return jdbc.query("""
            SELECT id, aggregate_id, event_type, attempts, max_attempts,
                   dead_lettered_at, last_error, created_at
              FROM outbox_event
             WHERE dead_lettered_at IS NOT NULL AND published_at IS NULL
             ORDER BY dead_lettered_at, created_at
             LIMIT ?
            """, (rs, row) -> new DeadLetterView(
                rs.getObject("id", UUID.class), rs.getObject("aggregate_id", UUID.class),
                rs.getString("event_type"), rs.getInt("attempts"), rs.getInt("max_attempts"),
                rs.getTimestamp("dead_lettered_at").toInstant(), rs.getString("last_error"),
                rs.getTimestamp("created_at").toInstant()
            ), limit);
    }

    @PostMapping("/{eventId}/replay")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ReplayResult replay(@PathVariable UUID eventId,
                               @Valid @RequestBody ReplayRequest request,
                               Authentication authentication) {
        String actor = authentication == null ? null : authentication.getName();
        if (actor == null || actor.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated operator is required");
        }
        return transactions.execute(status -> {
            List<Integer> priorAttempts = jdbc.query("""
                WITH candidate AS (
                    SELECT attempts
                      FROM outbox_event
                     WHERE id = ? AND dead_lettered_at IS NOT NULL AND published_at IS NULL
                     FOR UPDATE
                ), updated AS (
                    UPDATE outbox_event event
                       SET attempts = 0, dead_lettered_at = NULL,
                           next_attempt_at = now(), claimed_until = NULL,
                           claim_token = NULL, last_error = NULL
                      FROM candidate
                     WHERE event.id = ?
                    RETURNING candidate.attempts AS attempts_before
                )
                SELECT attempts_before FROM updated
                """, (rs, row) -> rs.getInt(1), eventId, eventId);
            if (priorAttempts.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Dead-letter event not found or no longer eligible for replay");
            }
            jdbc.update("""
                INSERT INTO outbox_replay_audit(event_id, actor, reason, attempts_before)
                VALUES (?, ?, ?, ?)
                """, eventId, actor, request.reason().trim(), priorAttempts.get(0));
            return new ReplayResult(eventId, "REQUEUED", Instant.now(),
                "Original eventId retained; delivery remains at-least-once.");
        });
    }

    public record ReplayRequest(@NotBlank @Size(max = 1000) String reason) {}
    public record DeadLetterView(UUID id, UUID aggregateId, String eventType, int attempts,
                                 int maxAttempts, Instant deadLetteredAt, String lastError,
                                 Instant createdAt) {}
    public record ReplayResult(UUID eventId, String status, Instant requestedAt, String note) {}
}
