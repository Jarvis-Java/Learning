package com.neighbourlink.notifications;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","notification-service","status","UP","responsibility","Template-driven email/SMS/push delivery with retry and dead-letter contracts.");
  }
}
