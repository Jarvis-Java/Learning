package com.neighbourlink.payments;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import static org.junit.jupiter.api.Assertions.*;
class PaymentControllerAuthorizationTest {
 @Test void lookupAndRefundRequireWorkerOrOperatorRole() throws Exception {
  var lookup=PaymentController.class.getMethod("byOrder",java.util.UUID.class).getAnnotation(PreAuthorize.class);
  var refund=PaymentController.class.getMethod("refund",java.util.UUID.class).getAnnotation(PreAuthorize.class);
  assertNotNull(lookup); assertNotNull(refund);
  assertEquals("hasAnyRole('COMPENSATION_WORKER', 'PLATFORM_ADMIN', 'SUPPORT_AGENT')",lookup.value());
  assertEquals(lookup.value(),refund.value());
 }
}