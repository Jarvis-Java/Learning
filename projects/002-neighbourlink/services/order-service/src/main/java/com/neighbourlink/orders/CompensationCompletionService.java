package com.neighbourlink.orders;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Applies the terminal order and saga transitions once every durable
 * compensation action for an order has completed.
 */
@Service
public class CompensationCompletionService {
    private final CompensationRetryService retries;
    private final CheckoutSagaService sagas;
    private final OrderRepository orders;
    private final OrderApplicationService orderService;

    public CompensationCompletionService(CompensationRetryService retries, CheckoutSagaService sagas,
            OrderRepository orders, OrderApplicationService orderService) {
        this.retries = retries;
        this.sagas = sagas;
        this.orders = orders;
        this.orderService = orderService;
    }

    @Transactional
    public boolean finalizeIfComplete(UUID orderId) {
        if (!retries.allTasksCompleted(orderId)) return false;

        var order = orders.findById(orderId).orElseThrow();
        if (order.getStatus() == OrderLifecycle.COMPENSATION_REQUIRED) {
            orderService.transition(orderId, OrderLifecycle.CANCELLED);
        }
        sagas.compensated(orderId);
        return true;
    }
}
