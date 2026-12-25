package com.neighbourlink.orders;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CheckoutSagaService {
    private final JdbcTemplate jdbc;
    private final int recoveryTimeoutMinutes;

    public CheckoutSagaService(JdbcTemplate jdbc,
            @Value("${app.saga.recovery-timeout-minutes:5}") int recoveryTimeoutMinutes) {
        this.jdbc = jdbc;
        this.recoveryTimeoutMinutes = recoveryTimeoutMinutes;
    }

    @Transactional
    public void start(UUID orderId, UUID tenantId, UUID customerId) {
        int inserted = jdbc.update("""
            INSERT INTO checkout_saga(order_id, tenant_id, customer_id, state, current_step)
            VALUES (?, ?, ?, 'RUNNING', 'STARTED')
            ON CONFLICT (order_id) DO NOTHING
            """, orderId, tenantId, customerId);
        if (inserted == 0) {
            throw new IllegalStateException("A checkout saga already exists for this order; inspect its durable state before retrying.");
        }
    }

    @Transactional
    public void stepStarted(UUID orderId, String stepName, String idempotencyKey) {
        jdbc.update("""
            INSERT INTO checkout_saga_step(order_id, step_name, state, attempts, idempotency_key, started_at)
            VALUES (?, ?, 'RUNNING', 1, ?, now())
            ON CONFLICT (order_id, step_name) DO UPDATE
               SET state = 'RUNNING', attempts = checkout_saga_step.attempts + 1,
                   idempotency_key = EXCLUDED.idempotency_key,
                   started_at = now(), completed_at = NULL, last_error = NULL
            """, orderId, stepName, idempotencyKey);
        jdbc.update("""
            UPDATE checkout_saga SET state='RUNNING', current_step=?, updated_at=now()
             WHERE order_id=? AND state NOT IN ('SUCCEEDED','MANUALLY_RESOLVED')
            """, stepName, orderId);
    }

    @Transactional
    public void stepSucceeded(UUID orderId, String stepName) {
        jdbc.update("""
            UPDATE checkout_saga_step SET state='SUCCEEDED', completed_at=now(), last_error=NULL
             WHERE order_id=? AND step_name=?
            """, orderId, stepName);
        jdbc.update("UPDATE checkout_saga SET updated_at=now() WHERE order_id=?", orderId);
    }

    @Transactional
    public void stepFailed(UUID orderId, String stepName, Exception failure) {
        String message = failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage();
        if (message.length() > 2000) message = message.substring(0, 2000);
        jdbc.update("""
            UPDATE checkout_saga_step SET state='FAILED', last_error=?, completed_at=now()
             WHERE order_id=? AND step_name=?
            """, message, orderId, stepName);
        jdbc.update("""
            UPDATE checkout_saga SET state='COMPENSATION_REQUIRED', current_step=?, last_error=?, updated_at=now()
             WHERE order_id=?
            """, stepName, message, orderId);
    }

    @Transactional
    public void compensationRequired(UUID orderId, String reason) {
        jdbc.update("""
            UPDATE checkout_saga SET state='COMPENSATION_REQUIRED', current_step='COMPENSATION',
                last_error=?, updated_at=now() WHERE order_id=?
            """, abbreviate(reason), orderId);
    }

    @Transactional
    public void complete(UUID orderId) {
        jdbc.update("""
            UPDATE checkout_saga SET state='SUCCEEDED', current_step='COMPLETED',
                completed_at=now(), updated_at=now(), last_error=NULL WHERE order_id=?
            """, orderId);
    }

    @Transactional
    public void compensated(UUID orderId) {
        jdbc.update("""
            UPDATE checkout_saga SET state='COMPENSATED', current_step='COMPENSATED',
                completed_at=now(), updated_at=now() WHERE order_id=?
            """, orderId);
    }

    @Transactional
    public void recoveryRequired(UUID orderId, String reason) {
        jdbc.update("""
            UPDATE checkout_saga SET state='RECOVERY_REQUIRED', current_step='MANUAL_RECONCILIATION',
                last_error=?, updated_at=now() WHERE order_id=?
            """, abbreviate(reason), orderId);
    }

    @Scheduled(fixedDelayString = "${app.saga.recovery-scan-ms:60000}")
    public void flagStaleSagas() {
        jdbc.update("""
            UPDATE checkout_saga
               SET state='RECOVERY_REQUIRED', current_step='STALE_EXECUTION',
                   last_error=COALESCE(last_error, 'Saga exceeded its execution lease; inspect downstream systems before retrying.'),
                   updated_at=now()
             WHERE state IN ('RUNNING','COMPENSATION_REQUIRED')
               AND updated_at < now() - (? * interval '1 minute')
            """, recoveryTimeoutMinutes);
    }

    public List<SagaRecord> findRecoveryQueue(int limit) {
        return jdbc.query("""
            SELECT order_id, tenant_id, customer_id, state, current_step, last_error,
                   created_at, updated_at
              FROM checkout_saga
             WHERE state IN ('RECOVERY_REQUIRED','COMPENSATION_REQUIRED')
             ORDER BY updated_at
             LIMIT ?
            """, (rs, row) -> map(rs), Math.max(1, Math.min(limit, 200)));
    }

    @Transactional
    public void resolve(UUID orderId, String resolution, String actor) {
        Integer activeTasks = jdbc.queryForObject("""
            SELECT count(*) FROM checkout_compensation_task
             WHERE order_id=? AND state IN ('PENDING','IN_PROGRESS')
            """, Integer.class, orderId);
        if (activeTasks != null && activeTasks > 0) {
            throw new IllegalStateException("Saga cannot be manually resolved while compensation tasks are pending or in progress.");
        }
        Integer exhaustedTasks = jdbc.queryForObject("""
            SELECT count(*) FROM checkout_compensation_task
             WHERE order_id=? AND state='EXHAUSTED'
            """, Integer.class, orderId);
        int changed = jdbc.update("""
            UPDATE checkout_saga
               SET state='MANUALLY_RESOLVED', current_step='OPERATOR_RESOLVED',
                   resolution_note=?, resolved_by=?, completed_at=now(), updated_at=now()
             WHERE order_id=? AND state IN ('RECOVERY_REQUIRED','COMPENSATION_REQUIRED')
            """, resolution, actor, orderId);
        if (changed == 0) throw new IllegalArgumentException("Saga is not awaiting manual resolution: " + orderId);
        jdbc.update("""
            INSERT INTO checkout_saga_resolution_audit(order_id, actor, resolution, exhausted_task_count)
            VALUES (?, ?, ?, ?)
            """, orderId, actor, resolution, exhaustedTasks == null ? 0 : exhaustedTasks);
    }

    public List<ResolutionAudit> resolutionAudit(UUID orderId) {
        return jdbc.query("""
            SELECT id, order_id, actor, resolution, exhausted_task_count, resolved_at
              FROM checkout_saga_resolution_audit
             WHERE order_id=? ORDER BY resolved_at DESC
            """, (rs, row) -> new ResolutionAudit(rs.getObject("id", UUID.class),
                rs.getObject("order_id", UUID.class), rs.getString("actor"), rs.getString("resolution"),
                rs.getInt("exhausted_task_count"), rs.getTimestamp("resolved_at").toInstant()), orderId);
    }

    private static SagaRecord map(ResultSet rs) throws SQLException {
        return new SagaRecord(rs.getObject("order_id", UUID.class),
            rs.getObject("tenant_id", UUID.class), rs.getObject("customer_id", UUID.class),
            rs.getString("state"), rs.getString("current_step"), rs.getString("last_error"),
            rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant());
    }

    private static String abbreviate(String value) {
        if (value == null) return "Unknown failure";
        return value.length() > 2000 ? value.substring(0, 2000) : value;
    }

    public record ResolutionAudit(UUID id, UUID orderId, String actor, String resolution, int exhaustedTaskCount, Instant resolvedAt) {}\n\n    public record SagaRecord(UUID orderId, UUID tenantId, UUID customerId, String state,
                             String currentStep, String lastError, Instant createdAt, Instant updatedAt) {}
}
