# ADR 0014: Suppress small feedback cohorts and audit analytics access

- Status: Accepted
- Date: 2026-12-27

## Context

Daily feedback aggregates can still disclose information when only a few ratings exist for a date. Administrative access to aggregate quality data is itself a privileged data access and should be attributable without copying feedback content into the audit trail.

## Decision

- Return a daily bucket only when at least five feedback rows contribute to it.
- Enforce the threshold in PostgreSQL with HAVING, after the date grouping, so sub-threshold rows never reach application serialization.
- Record a metadata-only audit event after a successful analytics query. Store the authenticated principal, fixed action/resource names, bounded date range, success outcome and a syntactically validated optional correlation ID.
- Never audit rating values, comments, conversation IDs, prompts, model output or per-user identifiers.

## Trade-offs and limitations

A threshold of five is a conservative baseline, not a formal differential-privacy guarantee. Adjacent overlapping date windows and external auxiliary information can still permit inference. This endpoint therefore exposes only fixed daily buckets over a bounded 90-day range; callers should not treat it as anonymous data. Higher-risk deployments should consider query budgets, privacy review and differential privacy.

The existing ADMIN role is the authorization boundary. The audit write occurs after the read and is not transactionally coupled to the read; an audit-store failure fails the request rather than silently returning an unaudited result. Failed authentication/authorization is handled by Spring Security and is outside this controller's success audit.

## Validation

- Unit tests cover the threshold boundary and verify SQL-level HAVING enforcement.
- Controller tests verify successful access audit metadata and correlation-ID allowlisting.

## References

- PostgreSQL SELECT / HAVING: https://www.postgresql.org/docs/current/sql-select.html
- Spring Boot security and method authorization: https://docs.spring.io/spring-boot/reference/web/spring-security.html
- OWASP ASVS 5.0: https://owasp.org/www-project-application-security-verification-standard/
- NIST SSDF SP 800-218: https://csrc.nist.gov/pubs/sp/800/218/final
