# Changelog
## 0.2.0 — Microservices review architecture
- Reworked prototype into ten independently packaged Spring Boot services.
- Added API gateway route definitions, PostGIS discovery query and service-specific persistence migrations.
- Added local Kafka, Redis, Keycloak, MinIO, observability stack.
- Added order saga/outbox, payment inbox, inventory ledger/reservation and delivery data schemas.
- Added GCP/AWS deployment blueprints, Helm baseline, OpenAPI/AsyncAPI contracts and role-aware frontend preview.

## 0.3.0-review — order workflow foundation
- Added persisted order creation and immutable line-item snapshots.
- Added required idempotency-key handling and lifecycle transition API.
- Added transactional JSON outbox writes for order creation and state changes.
- Added API validation/error mapping and unit tests for lifecycle behavior.
- Updated order-service and implementation status documentation.


## V4 - Checkout vertical slice
- Added catalog, merchant, inventory query and idempotent stock reservation APIs.
- Added payment sandbox, fulfillment job and notification APIs.
- Added checkout saga orchestration and order detail query.
- Added demo catalog, merchant and stock seed records.
- Added implementation status and production-readiness gaps.

## V5 engineering review increment (2026-12-25)
- Removed duplicate PostgreSQL database initialization source that could issue duplicate CREATE DATABASE statements during first startup.
- Tightened fulfillment lifecycle transitions with explicit allowed edges and optimistic conditional updates.
- Added delivery location event ingestion with coordinate and active-job-state validation.
- Added notification idempotency key persistence and payload mismatch detection.
- Hardened sandbox payment authorization against concurrent idempotency-key retries and mismatched payload reuse; made refund retries idempotent.
- Added an offline static repository verification script and refreshed implementation status with explicit release blockers.
- Runtime compilation and integration tests remain unverified because Maven and Docker are unavailable in this environment.
- Added explicit delivery lifecycle enum and a JUnit transition test; standalone Java smoke test passed locally (4 assertions).
- Added order idempotency payload validation and checkout compensation for ambiguous payment authorization responses and unassigned fulfillment jobs.
- Added service-specific error response handlers for fulfillment, payment, notification, merchant and catalog boundaries.
- Added the offline static verification script to the GitHub Actions backend job.

## V6 engineering increment — identity boundary

- Added Spring Security OAuth2 Resource Server support to identity-service.
- Added JWT issuer validation configuration using the Keycloak realm issuer.
- Added Keycloak realm-role and OAuth scope to Spring Security authority mapping.
- Restricted the internal identity metadata endpoint to `PLATFORM_ADMIN`; kept health probes public.
- Added a local Keycloak realm import with application client and platform/business roles.
- Added unit tests for JWT role/scope mapping and missing optional claims.
- Runtime verification remains pending because Maven and Docker are unavailable in this environment.

## V8 — reproducible review checkpoint (2026-12-25)
- Added `scripts/verify-local.sh` to run the checks available without Maven, Docker or downloaded frontend dependencies.
- Added a frontend store-search behavior smoke test using the locally available TypeScript compiler and Node.js.
- Recorded exact executed checks, environment blockers, incomplete capabilities and release gates in `docs/REVIEW_2026-12-25_FINAL_CHECKPOINT.md`.
- This increment does not claim full application completion or release certification.


## V10 — Kafka consumer inbox and dead-letter handling
- Added notification-service Kafka consumption for order lifecycle events.
- Added a PostgreSQL event inbox keyed by eventId; inbox insertion and notification creation share one transaction to make redelivery idempotent.
- Added bounded retry handling and dead-letter publishing to the source topic's .DLT topic.
- Added malformed/unsupported event validation and focused processor tests.
- Configured notification-service Kafka consumer/producer serializers, group and local Compose broker connection.
- Runtime Kafka, PostgreSQL migration, retry and DLT tests remain required; this increment is not release-certified.


## V11 — durable checkout saga checkpoints
- Added a persistent checkout saga record and per-step execution history for inventory, payment, fulfillment and notification calls.
- Checkout now records idempotency keys, attempts, step outcomes and compensation/recovery state.
- Added stale saga detection and operator-only recovery queue/resolution APIs for platform admins and support agents.
- Added explicit operator-assisted recovery policy; uncertain downstream actions are not blindly replayed.
- Runtime crash/restart, database and downstream integration tests remain required; not production-certified.


## V12 — bounded checkout compensation retries
- Added durable compensation tasks for payment refunds, fulfillment cancellation and inventory release.
- Failed immediate compensation attempts are persisted with resource-specific deduplication keys.
- Added leased claims, expired-claim recovery, exponential backoff capped at one hour and an eight-attempt ceiling.
- Added operator endpoints to inspect task state and trigger due retries using the authenticated support/admin identity.
- Automatically marks the saga compensated and cancels an order still in COMPENSATION_REQUIRED after every compensation task completes.
- Background execution and service-account authorization are intentionally deferred; retries are operator-triggered.
- Flyway, Maven, downstream integration and concurrency tests remain required.


## V13 — autonomous compensation worker foundation
- Added a scheduled, bounded compensation worker that polls due tasks and executes refund, fulfillment cancellation and inventory release actions.
- Added Keycloak client-credentials token acquisition; worker is disabled by default and requires explicit deployment configuration.
- Added COMPENSATION_WORKER authorization to fulfillment cancellation without granting platform-admin privileges.
- Consolidated saga worker configuration and added Compose environment wiring.
- Documented confidential Keycloak client provisioning, audience/role requirements and downstream authorization qualification.
- Runtime service-token, audience, role, concurrency and downstream integration tests remain required; do not enable until those gates pass.


## V14 — autonomous compensation lifecycle finalization
- Added a shared transactional finalizer for completed compensation task sets.
- Both operator-triggered retries and the scheduled worker now transition eligible orders to CANCELLED and mark their checkout saga COMPENSATED only after every durable compensation task is complete.
- Kept the worker disabled by default and documented remaining downstream authorization and runtime verification gates.


## V15 — compensation service authorization and observability
- Restricted payment lookup/refund and inventory reservation release to COMPENSATION_WORKER, PLATFORM_ADMIN or SUPPORT_AGENT.
- Corrected OAuth2 client-credentials form construction to use Spring's form encoder.
- Added safe scheduled-worker handling for token-provider outages and task-level Micrometer counters/timing.
- Added authorization metadata tests, token configuration tests and V15 operational guidance.
- Runtime Maven/JUnit, Keycloak and downstream integration checks remain required.


## V16 — guarded and audited saga resolution
- Prevented manual saga resolution while durable compensation tasks remain PENDING or IN_PROGRESS.
- Added a Flyway audit table recording operator identity, resolution note, exhausted-task count and timestamp.
- Added an operator-only resolution audit read endpoint.
- Runtime migration, transaction, authorization and integration checks remain outstanding.


## V17 — fenced transactional outbox delivery
- Added per-claim fencing tokens so a worker with an expired lease cannot mark an event published or reschedule it after another worker has reclaimed it.
- Added a configurable-by-migration retry ceiling (default 12) and durable dead-letter timestamp for events that exhaust delivery attempts.
- Excluded dead-lettered events from automatic polling and added Micrometer delivery outcome counters.
- Added Flyway V6 and operational guidance for inspecting and replaying dead-lettered events.
- Runtime PostgreSQL, Kafka, concurrency and crash/restart verification remain required.


## V18 — audited outbox dead-letter replay
- Added a PLATFORM_ADMIN-only API to inspect dead-lettered outbox rows and request controlled replay.
- Replay preserves the original event ID and payload while clearing terminal retry/lease state.
- Added transactional replay audit history with authenticated actor, reason, prior attempt count and timestamp.
- Added Flyway V7 and operational safety guidance; delivery remains at-least-once.
- Maven/JUnit, migration, authorization and Kafka replay tests remain required.
