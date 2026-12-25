package com.neighbourlink.orders;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface OrderLineRepository extends JpaRepository<OrderLine, UUID> { java.util.List<OrderLine> findAllByOrderId(UUID orderId); }
