package com.neighbourlink.orders;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CompensationRetryService {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public CompensationRetryService(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Transactional
    public void enqueue(UUID orderId, String actionType, String dedupeKey, Map<String, Object> payload) {
        try {
            jdbc.update("""
                INSERT INTO checkout_compensation_task
                    (id, order_id, action_type, dedupe_key, payload, state, attempts, max_attempts, next_attempt_at)
                VALUES (?, ?, ?, ?, ?::jsonb, 'PENDING', 0, 8, now())
                ON CONFLICT (order_id, action_type, dedupe_key) DO NOTHING
                """, UUID.randomUUID(), orderId, actionType, dedupeKey, mapper.writeValueAsString(payload));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Unable to serialize compensation task", ex);
        }
    }

    public List<Task> dueTasks(UUID orderId, int limit) {
        return jdbc.query("""
            SELECT id, order_id, action_type, dedupe_key, payload::text AS payload,
                   attempts, max_attempts, next_attempt_at, last_error
              FROM checkout_compensation_task
             WHERE order_id=? AND state='PENDING' AND next_attempt_at <= now()
               AND attempts < max_attempts
             ORDER BY next_attempt_at, created_at
             LIMIT ?
            """, (rs, n) -> new Task(rs.getObject("id", UUID.class),
                rs.getObject("order_id", UUID.class), rs.getString("action_type"),
                rs.getString("dedupe_key"), readPayload(rs.getString("payload")),
                rs.getInt("attempts"), rs.getInt("max_attempts"),
                rs.getTimestamp("next_attempt_at").toInstant(), rs.getString("last_error")),
            orderId, Math.max(1, Math.min(limit, 50)));
    }

    public List<Task> dueTasksForWorker(int limit) {
        return jdbc.query("""
            SELECT id, order_id, action_type, dedupe_key, payload::text AS payload,
                   attempts, max_attempts, next_attempt_at, last_error
              FROM checkout_compensation_task
             WHERE state='PENDING' AND next_attempt_at <= now() AND attempts < max_attempts
             ORDER BY next_attempt_at, created_at
             LIMIT ?
            """, (rs, n) -> new Task(rs.getObject("id", UUID.class),
                rs.getObject("order_id", UUID.class), rs.getString("action_type"),
                rs.getString("dedupe_key"), readPayload(rs.getString("payload")),
                rs.getInt("attempts"), rs.getInt("max_attempts"),
                rs.getTimestamp("next_attempt_at").toInstant(), rs.getString("last_error")),
            Math.max(1, Math.min(limit, 100)));
    }

    @Transactional
    public boolean claim(UUID taskId, String actor) {
        return jdbc.update("""
            UPDATE checkout_compensation_task
               SET state='IN_PROGRESS', claimed_by=?, claimed_until=now() + interval '2 minutes',
                   attempts=attempts+1, updated_at=now()
             WHERE id=? AND state='PENDING' AND next_attempt_at <= now()
               AND attempts < max_attempts
            """, actor, taskId) == 1;
    }

    @Scheduled(fixedDelayString = "${app.saga.compensation-lease-scan-ms:30000}")
    @Transactional
    public void requeueExpiredClaims() {
        jdbc.update("""
            UPDATE checkout_compensation_task
               SET state=CASE WHEN attempts >= max_attempts THEN 'EXHAUSTED' ELSE 'PENDING' END,
                   next_attempt_at=now(), claimed_until=NULL, claimed_by=NULL,
                   last_error=COALESCE(last_error, 'Retry worker lease expired before a result was recorded.'),
                   updated_at=now()
             WHERE state='IN_PROGRESS' AND claimed_until < now()
            """);
    }

    @Transactional
    public void complete(UUID taskId) {
        jdbc.update("""
            UPDATE checkout_compensation_task
               SET state='COMPLETED', completed_at=now(), updated_at=now(),
                   claimed_until=NULL, last_error=NULL
             WHERE id=? AND state='IN_PROGRESS'
            """, taskId);
    }

    @Transactional
    public void failed(UUID taskId, String error) {
        String message = error == null ? "Unknown downstream failure" : error;
        if (message.length() > 2000) message = message.substring(0, 2000);
        jdbc.update("""
            UPDATE checkout_compensation_task
               SET state=CASE WHEN attempts >= max_attempts THEN 'EXHAUSTED' ELSE 'PENDING' END,
                   next_attempt_at=now() + (LEAST(3600, 30 * power(2, GREATEST(0, attempts - 1))) * interval '1 second'),
                   last_error=?, claimed_until=NULL, claimed_by=NULL, updated_at=now()
             WHERE id=? AND state='IN_PROGRESS'
            """, message, taskId);
    }

    public QueueSummary queueSummary() {
        return jdbc.queryForObject("SELECT count(*) FILTER (WHERE state='PENDING') AS pending, " +
            "count(*) FILTER (WHERE state='IN_PROGRESS') AS in_progress, " +
            "count(*) FILTER (WHERE state='COMPLETED') AS completed, " +
            "count(*) FILTER (WHERE state='EXHAUSTED') AS exhausted, " +
            "min(next_attempt_at) FILTER (WHERE state='PENDING') AS oldest_pending_at " +
            "FROM checkout_compensation_task", (rs, row) -> {
                var timestamp = rs.getTimestamp("oldest_pending_at");
                return new QueueSummary(rs.getLong("pending"), rs.getLong("in_progress"),
                    rs.getLong("completed"), rs.getLong("exhausted"), timestamp == null ? null : timestamp.toInstant());
            });
    }

    public boolean allTasksCompleted(UUID orderId) {
        Integer total = jdbc.queryForObject("SELECT count(*) FROM checkout_compensation_task WHERE order_id=?", Integer.class, orderId);
        Integer completed = jdbc.queryForObject("SELECT count(*) FROM checkout_compensation_task WHERE order_id=? AND state='COMPLETED'", Integer.class, orderId);
        return total != null && total > 0 && total.equals(completed);
    }

    private com.fasterxml.jackson.databind.JsonNode readPayload(String payload) {
        try { return mapper.readTree(payload); }
        catch (JsonProcessingException ex) { throw new IllegalStateException("Stored compensation payload is invalid JSON", ex); }
    }

    public List<TaskSummary> listTasks(UUID orderId) {
        return jdbc.query("""
            SELECT id, action_type, dedupe_key, state, attempts, max_attempts,
                   next_attempt_at, last_error
              FROM checkout_compensation_task WHERE order_id=?
             ORDER BY created_at, action_type
            """, (rs, n) -> new TaskSummary(rs.getObject("id", UUID.class),
                rs.getString("action_type"), rs.getString("dedupe_key"), rs.getString("state"),
                rs.getInt("attempts"), rs.getInt("max_attempts"),
                rs.getTimestamp("next_attempt_at").toInstant(), rs.getString("last_error")), orderId);
    }

    public record QueueSummary(long pending, long inProgress, long completed, long exhausted, Instant oldestPendingAt) {}
    public record Task(UUID id, UUID orderId, String actionType, String dedupeKey,
                       com.fasterxml.jackson.databind.JsonNode payload, int attempts,
                       int maxAttempts, Instant nextAttemptAt, String lastError) {}
    public record TaskSummary(UUID id, String actionType, String dedupeKey, String state,
                              int attempts, int maxAttempts, Instant nextAttemptAt, String lastError) {}
}
