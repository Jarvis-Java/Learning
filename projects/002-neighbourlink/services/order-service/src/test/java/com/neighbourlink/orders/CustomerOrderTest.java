package com.neighbourlink.orders;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class CustomerOrderTest {
    @Test void newOrderStartsPendingAndTransitionsForward() {
        var order = new CustomerOrder(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            "INR", new BigDecimal("125.50"), "checkout-001");
        assertEquals(OrderLifecycle.PENDING, order.getStatus());
        order.transitionTo(OrderLifecycle.INVENTORY_RESERVED);
        order.transitionTo(OrderLifecycle.PAYMENT_AUTHORIZED);
        assertEquals(OrderLifecycle.PAYMENT_AUTHORIZED, order.getStatus());
    }
    @Test void invalidTransitionIsRejected() {
        var order = new CustomerOrder(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
            "INR", new BigDecimal("10.00"), "checkout-002");
        var error = assertThrows(IllegalOrderTransitionException.class,
            () -> order.transitionTo(OrderLifecycle.COMPLETED));
        assertTrue(error.getMessage().contains("PENDING"));
    }
}
