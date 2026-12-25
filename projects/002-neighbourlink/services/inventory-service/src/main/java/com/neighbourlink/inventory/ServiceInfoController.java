package com.neighbourlink.inventory;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","inventory-service","status","UP","responsibility","Stock ledger, optimistic concurrency, reservations and reconciliation.");
  }
}
