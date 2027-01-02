package com.neighbourlink.notifications;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class NotificationEventProcessorTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final NotificationEventProcessor processor =
        new NotificationEventProcessor(jdbc, new ObjectMapper());

    @Test
    void firstDeliveryWritesInboxAndNotification() {
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);

        assertDoesNotThrow(() -> processor.process(event()));

        verify(jdbc, times(2)).update(anyString(), any(Object[].class));
    }

    @Test
    void duplicateDeliveryStopsAfterInboxConflict() {
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(0);

        assertDoesNotThrow(() -> processor.process(event()));

        verify(jdbc, times(1)).update(anyString(), any(Object[].class));
    }

    @Test
    void malformedEventIsRejectedForDeadLetterHandling() {
        assertThrows(IllegalArgumentException.class, () -> processor.process("{not-json"));
        verifyNoInteractions(jdbc);
    }

    private static String event() {
        return """
            {
              "eventId":"%s",
              "eventType":"ORDER_CREATED",
              "eventVersion":1,
              "occurredAt":"2026-12-25T10:00:00Z",
              "tenantId":"%s",
              "correlationId":"checkout-123",
              "causationId":null,
              "aggregateId":"%s",
              "payload":{"customerId":"%s","storeId":"%s","status":"PENDING"}
            }
            """.formatted(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), UUID.randomUUID());
    }
}
