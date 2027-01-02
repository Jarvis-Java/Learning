package com.neighbourlink.orders;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderCommandController {
    private final OrderApplicationService service;
    public OrderCommandController(OrderApplicationService service) { this.service = service; }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderApi.OrderResponse create(@RequestHeader(value = "Idempotency-Key", required = false) String key,
                                        @RequestBody @Valid OrderApi.CreateOrderRequest request) {
        return OrderApi.OrderResponse.from(service.create(request, key));
    }
    @PostMapping("/{orderId}/transitions")
    public OrderApi.OrderResponse transition(@PathVariable UUID orderId,
                                             @RequestBody @Valid OrderApi.TransitionRequest request) {
        return OrderApi.OrderResponse.from(service.transition(orderId, request.target()));
    }
}
