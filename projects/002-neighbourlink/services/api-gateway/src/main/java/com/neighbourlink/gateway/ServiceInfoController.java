package com.neighbourlink.gateway;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","api-gateway","status","UP","responsibility","External API edge, route aggregation, correlation IDs and rate-limit boundary.");
  }
}
