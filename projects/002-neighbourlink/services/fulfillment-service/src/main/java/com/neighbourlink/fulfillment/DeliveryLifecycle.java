package com.neighbourlink.fulfillment;

import java.util.Set;

public enum DeliveryLifecycle {
    AWAITING_ASSIGNMENT,
    ASSIGNED,
    PICKED_UP,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED,
    CANCELLED;

    private static final Set<String> ALLOWED = Set.of(
        "AWAITING_ASSIGNMENT:ASSIGNED",
        "AWAITING_ASSIGNMENT:CANCELLED",
        "ASSIGNED:PICKED_UP",
        "PICKED_UP:OUT_FOR_DELIVERY",
        "OUT_FOR_DELIVERY:DELIVERED",
        "ASSIGNED:FAILED",
        "PICKED_UP:FAILED",
        "OUT_FOR_DELIVERY:FAILED"
    );

    public boolean canTransitionTo(DeliveryLifecycle next) {
        return ALLOWED.contains(name() + ":" + next.name());
    }
}
