# Test strategy

- Unit: domain invariants, order state transitions, inventory reservation math, idempotency.
- Component: service APIs with mocked downstream providers.
- Integration: PostgreSQL/PostGIS and Kafka using Testcontainers; Flyway upgrade tests.
- Contract: OpenAPI compatibility and AsyncAPI/event JSON Schema compatibility.
- E2E: customer discovery → cart → reserve stock → payment sandbox → merchant accept → delivery assignment → completion.
- Security: tenant isolation, IDOR, JWT validation, webhook signature/replay, rate limiting, secret scanning.
- Resilience: provider timeout, Kafka redelivery, DLQ, DB outage, duplicate event, saga compensation.
- Performance: geospatial query p95, checkout concurrency, Kafka lag and consumer recovery.
- Frontend: role navigation, accessibility, form validation and Playwright user journeys.

Current JUnit tests in service modules are smoke-level placeholders, not evidence of the full test strategy. Expand before production.
