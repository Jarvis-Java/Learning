package com.neighbourlink.identity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController
@RequestMapping("/internal/v1")
public class ServiceInfoController {
  @GetMapping("/info")
  public Map<String,String> info() {
    return Map.of("service","identity-service","status","UP","responsibility","Identity and tenant membership boundary. Production integration uses an external OIDC provider; local Keycloak is for development only.");
  }
}
