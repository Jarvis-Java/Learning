package com.neighbourlink.orders;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","order-service","status","UP","responsibility","Cart checkout orchestration, order state machine, idempotency and saga coordination.");
  }
}
