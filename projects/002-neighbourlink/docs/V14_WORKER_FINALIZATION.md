# NeighbourLink V14 — compensation worker finalization

## Change

V13 introduced scheduled execution of durable compensation tasks. V14 closes a lifecycle gap: the autonomous worker now invokes the same completion finalizer used by operator-triggered retries after each successful task.

The finalizer:
1. Checks the durable task table and returns without changing lifecycle state until at least one task exists and every task is COMPLETED.
2. Transitions an order from COMPENSATION_REQUIRED to CANCELLED.
3. Marks the checkout saga COMPENSATED.

The operation is transactional at the order-service boundary and is safe to call repeatedly. This keeps operator and worker completion behavior aligned.

## Operational behavior

- A task that fails remains subject to the existing retry/backoff policy; finalization is not attempted for that task.
- A successful task does not imply the order is fully compensated. Finalization occurs only when all persisted compensation tasks are complete.
- The worker remains disabled by default. Keep it disabled until the V13 Keycloak client, audience and downstream authorization gates have been verified.
- Payment and inventory least-privilege role enforcement is still a separate security change; do not treat this increment as closing that V13 production gate.

## Verification status

The code path and lifecycle transitions were reviewed against the existing order and saga APIs. Automated Maven/JUnit, PostgreSQL transaction, worker crash/restart, Keycloak role/audience and downstream integration tests have not been run in this environment. This PR is not production certification.
