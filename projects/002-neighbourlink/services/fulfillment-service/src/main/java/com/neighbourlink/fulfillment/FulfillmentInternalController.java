package com.neighbourlink.fulfillment;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/v1/fulfillment")
public class FulfillmentInternalController {
    private final JdbcTemplate jdbc;
    public FulfillmentInternalController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/jobs/by-order/{orderId}")
    public FulfillmentController.Job getByOrder(@PathVariable UUID orderId) {
        return jdbc.query("select id,order_id,merchant_id,status from delivery_job where order_id=?",
            (rs, n) -> new FulfillmentController.Job(rs.getObject("id", UUID.class),
                rs.getObject("order_id", UUID.class), rs.getObject("merchant_id", UUID.class), rs.getString("status")), orderId)
            .stream().findFirst().orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Delivery job not found for order: " + orderId));
    }
}
