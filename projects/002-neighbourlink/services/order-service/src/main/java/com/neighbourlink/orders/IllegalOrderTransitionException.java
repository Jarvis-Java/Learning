package com.neighbourlink.orders;
public class IllegalOrderTransitionException extends RuntimeException {
    public IllegalOrderTransitionException(OrderLifecycle from, OrderLifecycle to) {
        super("Order cannot transition from " + from + " to " + to);
    }
}
