package com.neighbourlink.fulfillment;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DeliveryLifecycleTest {
    @Test void permitsOnlyForwardDeliveryTransitions() {
        assertTrue(DeliveryLifecycle.AWAITING_ASSIGNMENT.canTransitionTo(DeliveryLifecycle.ASSIGNED));
        assertTrue(DeliveryLifecycle.ASSIGNED.canTransitionTo(DeliveryLifecycle.PICKED_UP));
        assertTrue(DeliveryLifecycle.PICKED_UP.canTransitionTo(DeliveryLifecycle.OUT_FOR_DELIVERY));
        assertTrue(DeliveryLifecycle.OUT_FOR_DELIVERY.canTransitionTo(DeliveryLifecycle.DELIVERED));
    }

    @Test void rejectsSkippedAndTerminalTransitions() {
        assertFalse(DeliveryLifecycle.AWAITING_ASSIGNMENT.canTransitionTo(DeliveryLifecycle.DELIVERED));
        assertFalse(DeliveryLifecycle.DELIVERED.canTransitionTo(DeliveryLifecycle.FAILED));
        assertFalse(DeliveryLifecycle.FAILED.canTransitionTo(DeliveryLifecycle.ASSIGNED));
    }

    @Test void permitsFailureOnlyBeforeDeliveryCompletion() {
        assertTrue(DeliveryLifecycle.ASSIGNED.canTransitionTo(DeliveryLifecycle.FAILED));
        assertTrue(DeliveryLifecycle.PICKED_UP.canTransitionTo(DeliveryLifecycle.FAILED));
        assertTrue(DeliveryLifecycle.OUT_FOR_DELIVERY.canTransitionTo(DeliveryLifecycle.FAILED));
    }
}
