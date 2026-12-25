package com.neighbourlink.payments;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","payment-service","status","UP","responsibility","Payment intents, provider adapters, signed webhook boundary and reconciliation.");
  }
}
