package com.neighbourlink.merchant;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","merchant-service","status","UP","responsibility","Merchant onboarding, verification, branches, opening hours and service areas.");
  }
}
