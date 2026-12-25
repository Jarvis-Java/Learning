package com.neighbourlink.catalog;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","catalog-service","status","UP","responsibility","Merchant product catalogue, variants, price lists and search contracts.");
  }
}
