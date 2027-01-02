package com.neighbourlink.orders;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class OrderLifecycleTest {
    @Test void happyPathMovesForward() {
        assertTrue(OrderLifecycle.PENDING.canTransitionTo(OrderLifecycle.INVENTORY_RESERVED));
        assertTrue(OrderLifecycle.INVENTORY_RESERVED.canTransitionTo(OrderLifecycle.PAYMENT_AUTHORIZED));
        assertTrue(OrderLifecycle.PAYMENT_AUTHORIZED.canTransitionTo(OrderLifecycle.MERCHANT_ACCEPTED));
    }
    @Test void terminalStateCannotBeReopened() {
        assertFalse(OrderLifecycle.COMPLETED.canTransitionTo(OrderLifecycle.CANCELLED));
    }
    @Test void paymentFailureCanRequireCompensation() {
        assertTrue(OrderLifecycle.INVENTORY_RESERVED.canTransitionTo(OrderLifecycle.COMPENSATION_REQUIRED));
    }
}
