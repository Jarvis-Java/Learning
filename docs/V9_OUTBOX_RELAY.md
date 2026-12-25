# NeighbourLink V9 — Order outbox relay

## Scope

V9 adds the first running relay between the order service's PostgreSQL transactional outbox and Kafka.

- Polls unpublished outbox records on a configurable schedule.
- Claims batches using PostgreSQL `FOR UPDATE SKIP LOCKED` and a time-limited lease.
- Publishes JSON event envelopes to `commerce.order.lifecycle.v1`, keyed by aggregate ID.
- Marks rows published only after Kafka acknowledges the send.
- Persists the last error and applies capped exponential retry delay after a failed send.
- Expired claims become eligible again after a process restart.

## Delivery guarantees

This is **at-least-once**, not exactly-once. A process can stop after Kafka accepts a record but before PostgreSQL stores `published_at`; that record can be sent again after the lease expires. Every consumer must persist/deduplicate `eventId` before applying side effects.

## Configuration

- `KAFKA_BOOTSTRAP_SERVERS` (default `localhost:9092`)
- `APP_OUTBOX_TOPIC` (default `commerce.order.lifecycle.v1`)
- `APP_OUTBOX_POLL_INTERVAL_MS` (default 1000)
- `APP_OUTBOX_BATCH_SIZE` (default 50)
- `APP_OUTBOX_LEASE_SECONDS` (default 60)
- `APP_OUTBOX_SEND_TIMEOUT_MS` (default 5000)

## Remaining work

Consumer inboxes and deduplication, dead-letter routing, poison-event operator tooling, durable saga recovery, and live multi-instance Kafka/PostgreSQL tests are not included in this increment.

## Verification status

Source and migration are added for review. Maven compilation, Flyway execution against PostgreSQL, Kafka publishing, retry timing, crash recovery and multi-instance contention have not yet been executed in this environment. This increment is not production-certified.
