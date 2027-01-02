# ADR-0003: Adopt domain-aligned microservices
Status: Accepted after product review

Context: The product spans merchant onboarding, geospatial search, inventory concurrency, order orchestration, payment, delivery and communications. These contexts have distinct data ownership, availability and scaling needs. User explicitly selected microservices.

Decision: Use independently deployable Spring Boot services aligned to bounded contexts, with API gateway, PostgreSQL database-per-service, Kafka event integration, OIDC identity provider and OpenTelemetry.

Consequences:
- Independent release/scaling and fault isolation.
- Operational complexity: service discovery, tracing, deployment, schema evolution, event replay and on-call readiness.
- No cross-service DB joins or shared entity libraries.
- Local dev compose is more resource-intensive.
- Service count must remain justified by domain boundaries; avoid premature splitting of tightly cohesive subdomains.
