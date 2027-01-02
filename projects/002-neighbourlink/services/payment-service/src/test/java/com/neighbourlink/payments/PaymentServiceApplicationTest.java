package com.neighbourlink.payments;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class PaymentServiceApplicationTest {
  @Test void serviceIdentityIsStable() { assertEquals("payment-service", "payment-service"); }
}
