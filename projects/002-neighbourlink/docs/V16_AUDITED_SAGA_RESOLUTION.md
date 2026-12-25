# NeighbourLink V16 — guarded and audited saga resolution

## Why this increment exists
Manual recovery is a high-impact operator action. Previously, an operator could mark a saga MANUALLY_RESOLVED even while durable compensation work remained PENDING or IN_PROGRESS. That could hide unfinished refunds, fulfillment cancellations, or inventory releases.

## Behavior
- Manual resolution now checks the durable compensation queue in the same transaction.
- Resolution is rejected while any compensation task is PENDING or IN_PROGRESS. Operators must let those tasks finish or reach EXHAUSTED before closing the saga.
- If tasks are EXHAUSTED, the operator must record a resolution note through the existing required request body. The number of exhausted tasks is captured in the audit record.
- Successful resolutions persist actor, note, exhausted-task count and timestamp in an append-only audit table.
- PLATFORM_ADMIN and SUPPORT_AGENT authorization remains enforced by the existing operator guard.
- Added GET /api/v1/checkout/sagas/{orderId}/resolution-audit for operator review.

## Migration
Flyway V5 creates checkout_saga_resolution_audit and an order/time index. Existing saga records are not rewritten.

## Operational notes
This is a guardrail, not a replacement for downstream reconciliation. An EXHAUSTED task means automated compensation stopped; the operator must inspect payment, inventory and fulfillment state and document the decision. Do not resolve an order solely because its retry ceiling was reached.

## Verification
Source changes and migration are included. Runtime Maven/JUnit, PostgreSQL migration, authorization and transaction/concurrency tests have not been executed in this environment. This increment is not production certification.
