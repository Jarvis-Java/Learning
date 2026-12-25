package com.neighbourlink.fulfillment;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","fulfillment-service","status","UP","responsibility","Delivery assignment, status transitions, proof of delivery and location sharing.");
  }
}
