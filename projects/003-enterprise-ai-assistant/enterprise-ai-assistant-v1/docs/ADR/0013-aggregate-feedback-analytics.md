# ADR 0013: Expose privacy-preserving feedback analytics

- Status: Accepted
- Date: 2026-12-26

## Context
Individual users can inspect their own feedback summary, but platform operators need trend signals to detect quality regressions and compare improvement windows. Exposing user names, message text or comments in an administrator dashboard would unnecessarily widen access to potentially sensitive conversation data.

## Decision
Provide an ADMIN-only daily aggregate endpoint over submitted assistant ratings. The API returns response counts, average rating, positive/negative counts and positive rate. It accepts an inclusive UTC date range capped at 90 days. SQL aggregates in PostgreSQL and never returns owner identifiers, comments, prompts or generated answers.

## Trade-offs and controls
- Aggregates are simple and auditable; no new materialized view or event pipeline is required at current scale.
- The query is bounded to 90 days and uses a timestamp predicate suitable for a future created_at index if volume warrants it.
- Small cohorts may still permit inference when combined with external knowledge; production deployments should apply minimum cohort suppression and access logging before exposing analytics broadly.
- Feedback is subjective, self-selected and not a ground-truth factuality label. Do not use it alone for automated model ranking or employment decisions.
- Dates are interpreted as UTC to keep daily buckets deterministic across deployment regions.

## Success criteria
- USER principals cannot call the endpoint; ADMIN is required.
- Requests outside the 90-day window or with reversed dates fail with 400.
- Returned rows are daily aggregates only, in ascending date order.
- No user identifiers or free-text content is returned.

## References
- Spring Security method authorization: https://docs.spring.io/spring-security/reference/servlet/authorization/method-security.html
- PostgreSQL aggregate functions: https://www.postgresql.org/docs/current/functions-aggregate.html
- OWASP ASVS 5.0: https://owasp.org/www-project-application-security-verification-standard/
- NIST SSDF SP 800-218: https://csrc.nist.gov/pubs/sp/800/218/final
