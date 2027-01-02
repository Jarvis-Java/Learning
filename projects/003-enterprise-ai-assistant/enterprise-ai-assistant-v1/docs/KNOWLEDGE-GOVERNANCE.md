# Knowledge source governance

New text and PDF uploads are staged for review and are not searchable until an ADMIN reviewer approves them. Self-approval is blocked, decisions require a reason, and publication failures remain retryable.

## Bounded review queue

The administrator review queue uses keyset pagination rather than offset pagination.

GET /api/v1/admin/knowledge/review-queue?limit=50

The response contains items and an opaque nextCursor. Pass the cursor unchanged to retrieve the next page:

GET /api/v1/admin/knowledge/review-queue?limit=50&cursor=<nextCursor>

- limit defaults to 50 and is restricted to 1–100.
- Results are ordered by submitted_at DESC, id DESC; the UUID is a deterministic tie-breaker when submissions share a timestamp.
- The next-page predicate compares the tuple (submitted_at, id), avoiding the growing scan cost and row-shift duplicates associated with large OFFSET values.
- A cursor is a navigation position only. It does not grant access; the endpoint remains ADMIN-only.
- Malformed or oversized cursors return HTTP 400. Clients must treat the cursor as opaque and must not edit or construct it.
- Queue membership is live: a document approved between page requests disappears from subsequent results. Pagination is not a long-lived database snapshot.

The query fetches at most 101 rows for a page size of 100 and returns no more than 100 items. This bounds database and response work for the administrator workflow.

## Security and operational notes

The cursor contains a timestamp and document UUID encoded for transport, not confidential data or an authorization claim. It is not signed because changing it cannot bypass ADMIN authorization or the fixed SUBMITTED status predicate. Do not log cursor values in application logs.

## Research

- [OWASP ASVS 5.0.0](https://asvs.owasp.org/) — published 30 May 2025; use as a testable application-security requirements baseline.
- [PostgreSQL row and tuple comparison](https://www.postgresql.org/docs/current/functions-comparisons.html) — tuple comparison semantics used by the keyset predicate.
- [Spring Data scrolling and keyset-based retrieval](https://docs.spring.io/spring-data/commons/reference/repositories/scrolling.html) — keyset pagination trade-offs and stable sort requirements.
- [OWASP API Security Project](https://owasp.org/www-project-api-security/) — authorization and resource-consumption risks for exposed APIs.

This increment does not claim a stable snapshot across pages and does not change document approval or vector publication semantics.
