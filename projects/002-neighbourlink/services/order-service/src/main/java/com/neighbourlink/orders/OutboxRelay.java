package com.neighbourlink.orders;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * At-least-once relay for the order service transactional outbox.
 * Consumers must deduplicate messages by eventId.
 */
@Component
public class OutboxRelay {
    private static final String CLAIM_SQL = """
        WITH candidates AS (
            SELECT id
              FROM outbox_event
             WHERE published_at IS NULL
               AND next_attempt_at <= now()
               AND (claimed_until IS NULL OR claimed_until < now())
             ORDER BY created_at
             FOR UPDATE SKIP LOCKED
             LIMIT ?
        )
        UPDATE outbox_event event
           SET claimed_until = now() + (? * interval '1 second')
          FROM candidates
         WHERE event.id = candidates.id
        RETURNING event.id, event.aggregate_id, event.event_type,
                  event.payload::text AS payload, event.created_at,
                  (SELECT customer_order.tenant_id
                     FROM customer_order
                    WHERE customer_order.id = event.aggregate_id) AS tenant_id
        """;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;
    private final String topic;
    private final int batchSize;
    private final int leaseSeconds;
    private final long sendTimeoutMillis;

    public OutboxRelay(JdbcTemplate jdbc, TransactionTemplate transactions,
                       KafkaTemplate<String, String> kafka, ObjectMapper mapper,
                       @Value("${app.outbox.topic:commerce.order.lifecycle.v1}") String topic,
                       @Value("${app.outbox.batch-size:50}") int batchSize,
                       @Value("${app.outbox.lease-seconds:60}") int leaseSeconds,
                       @Value("${app.outbox.send-timeout-ms:5000}") long sendTimeoutMillis) {
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.kafka = kafka;
        this.mapper = mapper;
        this.topic = topic;
        this.batchSize = batchSize;
        this.leaseSeconds = leaseSeconds;
        this.sendTimeoutMillis = sendTimeoutMillis;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:1000}")
    public void publishPendingEvents() {
        List<OutboxRecord> claimed = claimBatch();
        for (OutboxRecord record : claimed) {
            try {
                kafka.send(topic, record.aggregateId().toString(), createEnvelope(record))
                    .get(sendTimeoutMillis, TimeUnit.MILLISECONDS);
                markPublished(record.id());
            } catch (Exception failure) {
                if (failure instanceof InterruptedException) Thread.currentThread().interrupt();
                markFailed(record.id(), failure);
            }
        }
    }

    private List<OutboxRecord> claimBatch() {
        return transactions.execute(status -> jdbc.query(
            CLAIM_SQL,
            (rs, row) -> new OutboxRecord(
                rs.getObject("id", UUID.class),
                rs.getObject("aggregate_id", UUID.class),
                rs.getString("event_type"),
                rs.getString("payload"),
                rs.getTimestamp("created_at").toInstant(),
                rs.getObject("tenant_id", UUID.class)
            ),
            batchSize, leaseSeconds
        ));
    }

    private String createEnvelope(OutboxRecord record) throws Exception {
        ObjectNode envelope = mapper.createObjectNode();
        envelope.put("eventId", record.id().toString());
        envelope.put("eventType", record.eventType());
        envelope.put("eventVersion", 1);
        envelope.put("occurredAt", record.createdAt().toString());
        envelope.put("tenantId", record.tenantId().toString());
        envelope.put("correlationId", record.id().toString());
        envelope.putNull("causationId");
        envelope.put("aggregateId", record.aggregateId().toString());
        envelope.set("payload", mapper.readTree(record.payload()));
        return mapper.writeValueAsString(envelope);
    }

    private void markPublished(UUID id) {
        jdbc.update("""
            UPDATE outbox_event
               SET published_at = now(), claimed_until = NULL, last_error = NULL
             WHERE id = ?
            """, id);
    }

    private void markFailed(UUID id, Exception failure) {
        String message = failure.getMessage() == null
            ? failure.getClass().getSimpleName() : failure.getMessage();
        if (message.length() > 2000) message = message.substring(0, 2000);
        jdbc.update("""
            UPDATE outbox_event
               SET attempts = attempts + 1,
                   last_error = ?,
                   next_attempt_at = now()
                     + (LEAST(300, POWER(2, LEAST(attempts, 8))) * interval '1 second'),
                   claimed_until = NULL
             WHERE id = ?
            """, message, id);
    }

    private record OutboxRecord(UUID id, UUID aggregateId, String eventType,
                                String payload, Instant createdAt, UUID tenantId) {}
}
