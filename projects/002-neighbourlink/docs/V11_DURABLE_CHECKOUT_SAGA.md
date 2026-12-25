# NeighbourLink V11 — durable checkout saga checkpoints

## Scope

- Creates a durable saga record for each pending checkout.
- Records inventory reservation per order line, payment authorization, fulfillment creation and notification enqueue as independent steps.
- Stores step state, attempt count, idempotency key, timestamps and last error.
- Persists compensation-required, compensated, succeeded and recovery-required outcomes.
- Flags stale RUNNING/COMPENSATION_REQUIRED sagas using a scheduled recovery scan.
- Exposes a role-restricted recovery queue and operator resolution API.

## Operations API

- `GET /api/v1/checkout/sagas/recovery?limit=50`
- `POST /api/v1/checkout/sagas/{orderId}/resolve` with `{"resolution":"..."}`

Only PLATFORM_ADMIN and SUPPORT_AGENT realm roles may operate the recovery queue.

## Recovery safety

Checkout still executes synchronously in the request path. V11 adds durable checkpoints and operator-assisted reconciliation, not an autonomous saga worker. A process can fail after a downstream service commits but before the checkpoint commits. Therefore the service does not blindly replay uncertain calls. Operators must inspect downstream state and the recorded idempotency keys before resolving.

## Configuration

- `APP_SAGA_RECOVERY_TIMEOUT_MINUTES` (default 5)
- `APP_SAGA_RECOVERY_SCAN_MS` (default 60000)

## Verification

Maven compilation, Flyway execution, end-to-end checkout, crash/restart, concurrency and operator authorization tests must run in CI/Docker. This increment is not production-certified.
