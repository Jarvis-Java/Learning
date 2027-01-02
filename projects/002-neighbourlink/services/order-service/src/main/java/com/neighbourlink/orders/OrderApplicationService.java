package com.neighbourlink.orders;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.UUID;

@Service
public class OrderApplicationService {
    private final OrderRepository orders;
    private final OrderLineRepository lines;
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    public OrderApplicationService(OrderRepository orders, OrderLineRepository lines,
                                   JdbcTemplate jdbc, ObjectMapper mapper) {
        this.orders = orders; this.lines = lines; this.jdbc = jdbc; this.mapper = mapper;
    }

    @Transactional
    public CustomerOrder create(OrderApi.CreateOrderRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 150)
            throw new IllegalArgumentException("A valid Idempotency-Key header is required (max 150 chars)");
        var existing = orders.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            CustomerOrder prior = existing.get();
            BigDecimal requestedTotal = request.lines().stream()
                .map(line -> line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
            boolean headerMatches = prior.getTenantId().equals(request.tenantId())
                && prior.getCustomerId().equals(request.customerId())
                && prior.getStoreId().equals(request.storeId())
                && prior.getCurrency().equals(request.currency())
                && prior.getTotalAmount().compareTo(requestedTotal) == 0;
            var priorLines = lines.findAllByOrderId(prior.getId()).stream()
                .map(line -> line.getSku() + "|" + line.getProductName() + "|" + line.getQuantity() + "|" + line.getUnitPrice().stripTrailingZeros().toPlainString())
                .sorted().toList();
            var requestedLines = request.lines().stream()
                .map(line -> line.sku() + "|" + line.productName() + "|" + line.quantity() + "|" + line.unitPrice().stripTrailingZeros().toPlainString())
                .sorted().toList();
            if (!headerMatches || !priorLines.equals(requestedLines)) {
                throw new IllegalArgumentException("Idempotency-Key was already used with a different order payload");
            }
            return prior;
        }
        BigDecimal total = request.lines().stream()
            .map(line -> line.unitPrice().multiply(BigDecimal.valueOf(line.quantity())))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        var order = orders.saveAndFlush(new CustomerOrder(request.tenantId(), request.customerId(),
            request.storeId(), request.currency(), total, idempotencyKey));
        lines.saveAll(request.lines().stream().map(line -> new OrderLine(order.getId(), line.sku(),
            line.productName(), line.quantity(), line.unitPrice())).toList());
        writeOutbox(order, "ORDER_CREATED");
        return order;
    }

    @Transactional
    public CustomerOrder transition(UUID id, OrderLifecycle target) {
        var order = orders.findById(id).orElseThrow(() -> new EntityNotFoundException("Order not found: " + id));
        order.transitionTo(target);
        orders.save(order);
        writeOutbox(order, "ORDER_" + target.name());
        return order;
    }

    private void writeOutbox(CustomerOrder order, String eventType) {
        try {
            String payload = mapper.writeValueAsString(new OrderApi.OrderResponse(order.getId(),
                order.getCustomerId(), order.getStoreId(), order.getStatus(), order.getCurrency(),
                order.getTotalAmount(), order.getCreatedAt()));
            jdbc.update("INSERT INTO outbox_event(id, aggregate_type, aggregate_id, event_type, payload) VALUES (?, ?, ?, ?, ?::jsonb)",
                UUID.randomUUID(), "CUSTOMER_ORDER", order.getId(), eventType, payload);
        } catch (Exception ex) { throw new IllegalStateException("Unable to record order event", ex); }
    }
}
