# NeighbourLink V18 — audited dead-letter inspection and replay

## Scope
V17 introduced fenced outbox claims and bounded retries. V18 adds an operator API for inspecting terminal failures and deliberately re-queueing a selected event.

## API
- `GET /internal/admin/outbox/dead-letters?limit=50` lists unpublished dead letters. Limit is constrained to 1–100.
- `POST /internal/admin/outbox/dead-letters/{eventId}/replay` accepts a required reason (maximum 1,000 characters).
- Both endpoints require `PLATFORM_ADMIN`.
- The authenticated principal name is recorded as the operator; callers cannot supply or override the actor.
- Replay is conditional on the row still being unpublished and dead-lettered. A concurrent replay or already-published event is not re-queued.
- Replay resets attempts and clears dead-letter, lease, fencing and error state. The existing row, event ID and payload are retained.
- Flyway V7 creates replay audit history with event, actor, reason, prior attempt count and timestamp.

## Operational safety
Inspect the event payload and error, compare the aggregate's current state, and verify downstream side effects before replay. Replaying preserves eventId to support consumer deduplication, but delivery remains at-least-once: a previous Kafka send may have succeeded even when the relay did not record success. Confirm downstream idempotency before using this endpoint. The API does not claim exactly-once delivery.

## Verification and limitations
Maven/JUnit, PostgreSQL/Flyway, authorization integration, replay race/concurrency and Kafka redelivery tests have not been executed here. Verify method security is enabled for this service and that the identity mapping grants `ROLE_PLATFORM_ADMIN` before exposing these routes. This increment is not production certification.
