# NeighbourLink V12 — bounded checkout compensation retries

## Scope

V12 adds a durable compensation task queue for failed checkout cleanup operations.

- Tasks cover payment refund, fulfillment cancellation and per-SKU inventory release.
- Tasks are idempotently inserted by order, action type and deduplication key.
- Claims use a short lease so concurrent operators do not execute the same task at once; expired claims can be reclaimed.
- Failures use exponential backoff (30 seconds, doubling, capped at one hour) and stop after eight attempts.
- Tasks become COMPLETED or EXHAUSTED and retain the last error for investigation.
- Support/platform operators can inspect tasks and trigger due retries.

## Operations APIs

- `GET /api/v1/checkout/sagas/{orderId}/compensations`
- `POST /api/v1/checkout/sagas/{orderId}/compensations/retry` with optional `{"limit":10}`

Only PLATFORM_ADMIN and SUPPORT_AGENT roles may inspect or execute retries.

## Safety boundaries

Retries are operator-triggered and use the authenticated operator's JWT for downstream service calls. The system does not run unauthenticated background calls or retry forward checkout steps. Compensation endpoints are called with the original order/resource identifiers and are expected to be idempotent. A 404 means the resource to compensate does not exist and is treated as already compensated. When every task completes, the saga is marked COMPENSATED and an order in COMPENSATION_REQUIRED transitions to CANCELLED.

EXHAUSTED tasks remain visible for investigation. Operators must verify payment and stock state before manually resolving the parent saga.

## Not included

This is not a fully autonomous saga worker. Automated background execution requires a dedicated service identity with narrowly scoped service-to-service authorization, monitoring and operational controls. V12 lays the durable retry foundation while retaining explicit operator control.

## Verification

Flyway V4, Maven tests, database concurrency, downstream authorization/idempotency and retry timing tests must execute in CI/Docker. This review increment is not production-certified.
