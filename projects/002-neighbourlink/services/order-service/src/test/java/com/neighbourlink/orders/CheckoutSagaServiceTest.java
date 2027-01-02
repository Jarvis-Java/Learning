package com.neighbourlink.orders;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CheckoutSagaServiceTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final CheckoutSagaService sagas = new CheckoutSagaService(jdbc, 5);

    @Test
    void startsDurableSagaAndWritesStepCheckpoint() {
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        UUID order = UUID.randomUUID(), tenant = UUID.randomUUID(), customer = UUID.randomUUID();
        sagas.start(order, tenant, customer);
        sagas.stepStarted(order, "PAYMENT_AUTHORIZATION", "order-" + order + "-payment");
        sagas.stepSucceeded(order, "PAYMENT_AUTHORIZATION");
        sagas.complete(order);
        verify(jdbc, times(6)).update(anyString(), any(Object[].class));
    }

    @Test
    void compensationAndRecoveryArePersisted() {
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        UUID order = UUID.randomUUID();
        sagas.compensationRequired(order, "Payment response timed out");
        sagas.recoveryRequired(order, "Refund status unknown");
        verify(jdbc, times(2)).update(anyString(), any(Object[].class));
    }

    @Test
    void operatorResolutionRequiresMatchingRecoverableSaga() {
        UUID order = UUID.randomUUID();
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(0);
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> sagas.resolve(order, "Verified payment refund and stock release", "operator-1"));
    }
}
