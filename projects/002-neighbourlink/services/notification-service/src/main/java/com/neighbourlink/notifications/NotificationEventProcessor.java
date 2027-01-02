package com.neighbourlink.notifications;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Applies an order event once per eventId. Inbox insertion and notification
 * creation share one database transaction so a retry cannot lose the effect.
 */
@Service
public class NotificationEventProcessor {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;

    public NotificationEventProcessor(JdbcTemplate jdbc, ObjectMapper mapper) {
        this.jdbc = jdbc;
        this.mapper = mapper;
    }

    @Transactional
    public void process(String rawEvent) {
        final JsonNode envelope;
        try {
            envelope = mapper.readTree(rawEvent);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Kafka event is not valid JSON", ex);
        }

        UUID eventId = requiredUuid(envelope, "eventId");
        UUID tenantId = requiredUuid(envelope, "tenantId");
        UUID aggregateId = requiredUuid(envelope, "aggregateId");
        String eventType = requiredText(envelope, "eventType");
        JsonNode payload = envelope.path("payload");
        UUID customerId = requiredUuid(payload, "customerId");
        String status = requiredText(payload, "status");

        if (!eventType.startsWith("ORDER_")) {
            throw new IllegalArgumentException("Unsupported order event type: " + eventType);
        }

        int inserted = jdbc.update("""
            INSERT INTO event_inbox(event_id, tenant_id, event_type, aggregate_id, payload)
            VALUES (?, ?, ?, ?, ?::jsonb)
            ON CONFLICT (event_id) DO NOTHING
            """, eventId, tenantId, eventType, aggregateId, rawEvent);

        if (inserted == 0) {
            return; // Kafka redelivery: the original transaction already committed.
        }

        String message = "Your order " + aggregateId + " is now " + status + ".";
        jdbc.update("""
            INSERT INTO notification(id, recipient_id, channel, event_type, message, status, idempotency_key)
            VALUES (?, ?, 'IN_APP', ?, ?, 'QUEUED', ?)
            ON CONFLICT (idempotency_key) DO NOTHING
            """, UUID.randomUUID(), customerId, eventType, message, "kafka-event:" + eventId);
    }

    private static UUID requiredUuid(JsonNode node, String field) {
        String value = requiredText(node, field);
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Kafka event field '" + field + "' must be a UUID", ex);
        }
    }

    private static String requiredText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull() || !value.isValueNode() || value.asText().isBlank()) {
            throw new IllegalArgumentException("Kafka event is missing required field: " + field);
        }
        return value.asText();
    }
}
