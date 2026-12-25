# Fulfillment Service

**Port:** 8098

**Responsibility:** Delivery assignment, status transitions, proof of delivery and location sharing.

**Boundary rules**
- Own this service's persistence and schema; no cross-service database reads/writes.
- Publish domain events via the event contract/outbox pattern; consumers must be idempotent.
- Expose versioned APIs; never leak persistence entities as public API contracts.
- Enforce tenant scope and object-level authorization at every business operation.
- Add timeout, retry with jitter, circuit breaker and bulkhead around remote calls.

This service currently includes its executable Spring Boot entry point, health/metadata endpoint, container definition and configuration baseline. Domain-specific production workflows are tracked in `docs/IMPLEMENTATION_STATUS.md`.
