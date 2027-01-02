# NeighbourLink V10 — Kafka consumer inbox and DLT

## Scope

V10 adds an order-event consumer to notification-service.

- Consumes `commerce.order.lifecycle.v1` using a dedicated consumer group.
- Validates the event envelope, tenant, aggregate and customer identifiers.
- Persists the event ID in `event_inbox` before creating an in-app notification.
- Performs inbox insertion and notification creation in one PostgreSQL transaction.
- Treats a duplicate event ID as an already-applied message and returns without creating a second notification.
- Retries unexpected processing failures three times with a one-second fixed delay, then publishes the record to `commerce.order.lifecycle.v1.DLT`.
- Sends malformed or unsupported event payloads directly to the DLT without repeated retries.

## Idempotency and offset behavior

The database transaction commits before the Kafka listener returns and the consumer offset is committed. If the process stops after the database commit but before offset commit, Kafka can redeliver the record. The primary key on `event_inbox.event_id` makes that redelivery a no-op.

The notification's idempotency key is also derived from the event ID as a second guard.

## Configuration

- `KAFKA_BOOTSTRAP_SERVERS`
- `KAFKA_CONSUMER_GROUP`
- `APP_ORDER_EVENTS_TOPIC`
- `KAFKA_DLT_SUFFIX` (default `.DLT`)

## Operational notes

The DLT topic must be provisioned with a partition count compatible with the source topic. Local Kafka auto-topic creation may create it on first use, but production deployments should provision topics, retention, ACLs and monitoring explicitly. DLT inspection/replay tooling and alerting are not included yet.

## Verification status

Processor unit tests are included for first delivery, duplicate delivery and malformed JSON. Maven compilation, Flyway migration, Kafka container consumption, retry behavior, DLT publishing and process-restart tests still need to run in CI or a Docker-enabled environment. This increment is not production-certified.
