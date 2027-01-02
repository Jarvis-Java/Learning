package com.neighbourlink.discovery;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","discovery-service","status","UP","responsibility","Geospatial store discovery with PostGIS radius queries and category filters.");
  }
}
