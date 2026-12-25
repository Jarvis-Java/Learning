# NeighbourLink V15 — service authorization and worker observability

## Scope
V15 closes the downstream authorization gap left by the autonomous compensation worker foundation and adds operational telemetry for unattended execution.

## Authorization
- Payment lookup-by-order and refund endpoints require COMPENSATION_WORKER, PLATFORM_ADMIN or SUPPORT_AGENT.
- Inventory reservation release requires the same role set.
- Shared security converts Keycloak realm roles to ROLE_* authorities and enables method security.
- Ordinary stock reservation and payment authorization are unchanged.
- Grant the worker service account only COMPENSATION_WORKER; never PLATFORM_ADMIN or SUPPORT_AGENT.

## Worker reliability and telemetry
- OAuth2 client-credentials form submission now uses Spring's MultiValueMap form encoder.
- Token-provider failures are contained at the scheduled poll boundary.
- Micrometer metrics: neighbourlink.compensation.worker.poll{result=started}; neighbourlink.compensation.worker.token{result=failure}; neighbourlink.compensation.worker.task{result=completed|failed}; neighbourlink.compensation.worker.task.duration.
- Logs contain task identifiers and exception classes only. Tokens, secrets and downstream response bodies are not logged.
- Bounded batches, database leases, exponential backoff and the attempt ceiling remain in place.

## Deployment requirements
1. Provision the confidential Keycloak client and map the API audience as documented in V13.
2. Grant only COMPENSATION_WORKER to its service account.
3. Inject the secret through the deployment secret manager.
4. Confirm payment, inventory and fulfillment validate issuer, signature, audience and the dedicated role.
5. Keep APP_SAGA_WORKER_ENABLED=false until authorization and integration tests pass.
6. Alert on token failures, exhausted tasks, retry age and task failure rate. Export Micrometer metrics via Actuator/Prometheus.

## Tests and verification
Added focused tests for payment and inventory authorization metadata and worker token configuration. These tests are authored, not executed. Maven/JUnit, PostgreSQL, Keycloak token issuance, downstream HTTP authorization, concurrency, crash/restart and end-to-end compensation remain unverified. This PR is not production certification.


## Operator queue visibility

Added `GET /api/v1/checkout/sagas/compensations/summary`, protected by the existing PLATFORM_ADMIN/SUPPORT_AGENT operator guard. It returns PENDING, IN_PROGRESS, COMPLETED and EXHAUSTED task counts plus the oldest pending task's next-attempt timestamp. This complements Prometheus metrics with a compact support-tool snapshot.
