package com.neighbourlink.inventory;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import static org.junit.jupiter.api.Assertions.*;
class InventoryCommandAuthorizationTest {
 @Test void releaseRequiresWorkerOrOperatorRole() throws Exception {
  var annotation=InventoryCommandController.class.getMethod("release",java.util.UUID.class,String.class,InventoryCommandController.QuantityRequest.class).getAnnotation(PreAuthorize.class);
  assertNotNull(annotation);
  assertEquals("hasAnyRole('COMPENSATION_WORKER', 'PLATFORM_ADMIN', 'SUPPORT_AGENT')",annotation.value());
 }
}