# ADR-0004: Use an orchestrated saga for checkout
Status: Accepted

Context: Checkout spans order, inventory, payment and fulfillment databases; ACID cannot span all services safely.

Decision: Persist saga state in order service, use idempotent commands/events, outbox/inbox and compensating actions. Reserve stock with TTL; authorize payment before capture according to provider capability and merchant acceptance policy.

Consequences: Eventual consistency and visible pending states. Requires reconciliation jobs, poison-event handling, idempotency key retention, timeout policies and operator tooling.
