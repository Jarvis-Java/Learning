package com.neighbourlink.orders;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CompensationRetryServiceTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final CompensationRetryService service = new CompensationRetryService(jdbc, new ObjectMapper());

    @Test
    void enqueueIsIdempotentByOrderActionAndResourceKey() {
        UUID orderId = UUID.randomUUID();
        service.enqueue(orderId, "INVENTORY_RELEASE", "sku-1",
            Map.of("storeId", UUID.randomUUID().toString(), "sku", "sku-1", "quantity", 2));
        verify(jdbc).update(contains("ON CONFLICT (order_id, action_type, dedupe_key) DO NOTHING"),
            any(), eq(orderId), eq("INVENTORY_RELEASE"), eq("sku-1"), anyString());
    }

    @Test
    void claimUsesAtomicConditionalUpdate() {
        UUID taskId = UUID.randomUUID();
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        org.junit.jupiter.api.Assertions.assertTrue(service.claim(taskId, "support-operator"));
        verify(jdbc).update(contains("claimed_until"), eq("support-operator"), eq(taskId));
    }

    @Test
    void retryFailurePersistsErrorAndExponentialBackoff() {
        UUID taskId = UUID.randomUUID();
        service.failed(taskId, "Downstream timeout");
        verify(jdbc).update(contains("power(2"), eq("Downstream timeout"), eq(taskId));
    }

    @Test
    void expiredClaimsAreRequeuedOrExhaustedByAttemptLimit() {
        service.requeueExpiredClaims();
        verify(jdbc).update(contains("state='IN_PROGRESS' AND claimed_until < now()"));
        verify(jdbc).update(contains("WHEN attempts >= max_attempts THEN 'EXHAUSTED'"));
    }
}
