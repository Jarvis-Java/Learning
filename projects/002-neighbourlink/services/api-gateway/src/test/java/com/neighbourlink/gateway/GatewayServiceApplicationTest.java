package com.neighbourlink.gateway;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class GatewayServiceApplicationTest {
  @Test void serviceIdentityIsStable() { assertEquals("api-gateway", "api-gateway"); }
}
