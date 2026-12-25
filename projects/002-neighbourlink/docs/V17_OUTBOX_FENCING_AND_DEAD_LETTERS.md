# NeighbourLink V17 — fenced outbox delivery and bounded dead-lettering

## Problem
The order outbox relay uses database leases and Kafka sends. A slow sender can outlive its lease; another relay may reclaim the row. Without fencing, the original sender can later mark the row published or failed even though it no longer owns the claim.

## Delivery fencing
- Each claim assigns a fresh UUID claim_token.
- The token is returned with the claimed event.
- Published and failure updates include both event ID and claim token.
- If the lease expired and another worker reclaimed the event, the old token no longer matches and the stale update affects zero rows.
- Lease expiry can still cause duplicate Kafka delivery. The relay remains at-least-once; consumers must deduplicate by eventId.

## Bounded retries and dead-letter state
- Flyway V6 adds max_attempts (default 12) and dead_lettered_at.
- Rows are eligible only while attempts < max_attempts and dead_lettered_at is null.
- The final failed attempt marks the event dead-lettered; the row remains stored for inspection.
- Automatic polling does not retry dead-lettered events.

## Metrics
- neighbourlink.outbox.events{result=claimed|published|retry_scheduled|dead_lettered}

## Operator guidance
Inspect the event payload and last_error, compare the aggregate's current state, and verify consumer-side effects before any manual replay. Preserve eventId when replaying so consumers can deduplicate. A replay procedure and secured operator API are future work; do not edit database rows casually.

## Verification
Source and Flyway migration are included. Maven/JUnit, PostgreSQL migration, Kafka broker, concurrent relay and crash/restart tests have not been executed here. This increment is not production certification.
