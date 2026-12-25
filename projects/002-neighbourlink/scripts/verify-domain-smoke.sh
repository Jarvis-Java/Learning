#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT
javac -d "$WORK" \
  "$ROOT/services/order-service/src/main/java/com/neighbourlink/orders/OrderLifecycle.java" \
  "$ROOT/services/order-service/src/main/java/com/neighbourlink/orders/IllegalOrderTransitionException.java" \
  "$ROOT/services/fulfillment-service/src/main/java/com/neighbourlink/fulfillment/DeliveryLifecycle.java"
cat > "$WORK/DomainSmoke.java" <<'JAVA'
import com.neighbourlink.orders.OrderLifecycle;
import com.neighbourlink.fulfillment.DeliveryLifecycle;
public class DomainSmoke {
  public static void main(String[] args) {
    check(OrderLifecycle.PENDING.canTransitionTo(OrderLifecycle.INVENTORY_RESERVED));
    check(OrderLifecycle.INVENTORY_RESERVED.canTransitionTo(OrderLifecycle.PAYMENT_AUTHORIZED));
    check(!OrderLifecycle.COMPLETED.canTransitionTo(OrderLifecycle.CANCELLED));
    check(DeliveryLifecycle.AWAITING_ASSIGNMENT.canTransitionTo(DeliveryLifecycle.ASSIGNED));
    check(!DeliveryLifecycle.DELIVERED.canTransitionTo(DeliveryLifecycle.FAILED));
    System.out.println("DOMAIN SMOKE TESTS: 5 assertions passed");
  }
  private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
}
JAVA
javac -cp "$WORK" -d "$WORK" "$WORK/DomainSmoke.java"
java -cp "$WORK" DomainSmoke
