# ADR 0015: Bound feedback analytics query differencing

- Status: Accepted
- Date: 2026-12-27

## Context

Minimum cohort suppression prevents a single daily response from being returned, but repeated administrator queries can still enable differencing or excessive probing. A process-local limiter is insufficient because the service may run on multiple replicas.

## Decision

- Allow at most 20 daily analytics requests per authenticated administrator, using UTC calendar days.
- Enforce the limit in PostgreSQL with one atomic INSERT/ON CONFLICT update. The conditional update returns no row when exhausted and the API responds with HTTP 429.
- Use the authenticated principal from Spring Security; callers cannot select another principal or reset their budget.
- Keep the budget table free of query parameters, feedback content and response values.

## Operations and trade-offs

The primary key serializes concurrent increments for one principal/day across replicas. A successful query consumes budget before executing analytics; failed downstream queries still consume a unit, preventing repeated expensive or probing attempts. Rows are retained as operational counters; define a retention policy and purge old rows in a scheduled maintenance process before production at scale.

The limit is a coarse abuse control, not differential privacy. It does not prevent collusion between administrators or inference from external data. The limit may need configuration and tenant-level policy after operational measurement.

## Validation

Unit tests cover atomic SQL shape, exhaustion mapping and invalid principals. PostgreSQL integration tests should verify concurrent increments and the 20/21 boundary in CI.

## References

- PostgreSQL INSERT / ON CONFLICT: https://www.postgresql.org/docs/current/sql-insert.html
- Spring Boot security: https://docs.spring.io/spring-boot/reference/web/spring-security.html
- OWASP ASVS 5.0: https://owasp.org/www-project-application-security-verification-standard/
- NIST SSDF SP 800-218: https://csrc.nist.gov/pubs/sp/800/218/final
