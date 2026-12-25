package com.neighbourlink.orders;
public enum OrderLifecycle {
    PENDING, INVENTORY_RESERVED, PAYMENT_AUTHORIZED, MERCHANT_ACCEPTED,
    PREPARING, READY_FOR_PICKUP, OUT_FOR_DELIVERY, COMPLETED,
    CANCELLED, COMPENSATION_REQUIRED, FAILED;

    public boolean canTransitionTo(OrderLifecycle next) {
        return switch (this) {
            case PENDING -> next == INVENTORY_RESERVED || next == CANCELLED || next == FAILED;
            case INVENTORY_RESERVED -> next == PAYMENT_AUTHORIZED || next == CANCELLED || next == COMPENSATION_REQUIRED;
            case PAYMENT_AUTHORIZED -> next == MERCHANT_ACCEPTED || next == CANCELLED || next == COMPENSATION_REQUIRED;
            case MERCHANT_ACCEPTED -> next == PREPARING || next == CANCELLED;
            case PREPARING -> next == READY_FOR_PICKUP || next == CANCELLED;
            case READY_FOR_PICKUP -> next == OUT_FOR_DELIVERY || next == COMPLETED;
            case OUT_FOR_DELIVERY -> next == COMPLETED;
            case COMPENSATION_REQUIRED -> next == CANCELLED || next == FAILED;
            default -> false;
        };
    }
}
