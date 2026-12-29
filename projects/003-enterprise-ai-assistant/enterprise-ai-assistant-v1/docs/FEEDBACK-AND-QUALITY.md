# Assistant feedback and quality signals

## User API

Submit or replace a rating for an assistant message:

```http
POST /api/v1/conversations/{conversationId}/messages/{messageId}/feedback
Content-Type: application/json

{
  "rating": 5,
  "category": "HELPFUL",
  "comment": "The explanation was clear."
}
```

The rating is an integer from 1 to 5. Categories are optional and default to GENERAL. Comments are optional and limited to 1,000 characters. The endpoint returns 204 on success and 404 when the message is not an assistant message owned by the authenticated principal. Repeating the request updates the existing rating rather than creating a duplicate.

List feedback for an owned conversation:

```http
GET /api/v1/conversations/{conversationId}/feedback
```

Get the current principal's aggregate quality signals:

```http
GET /api/v1/feedback/summary
```

## Administrator analytics

`GET /api/v1/admin/feedback/daily?from=2026-12-01&to=2026-12-26` returns UTC daily aggregates for an inclusive range of at most 90 days. The endpoint requires ROLE_ADMIN and returns response count, average rating, positive (4–5) and negative (1–2) counts, and positive rate. Ratings of 3 are neutral and are included in the denominator.

`GET /api/v1/admin/feedback/weekly?from=2026-12-01&to=2026-12-26` returns the same aggregate measures grouped into Monday-anchored UTC weeks. The requested date range remains inclusive; the first and last week may therefore be partial weeks. Week boundaries are calculated in PostgreSQL using `date_trunc('week', created_at AT TIME ZONE 'UTC')`, avoiding dependence on the database session timezone. A weekly bucket is emitted only when at least five feedback records fall inside the requested range for that week.

**Small-cohort suppression:** a daily or weekly row is returned only when at least five ratings contributed to that bucket. Smaller groups are omitted in PostgreSQL using `HAVING COUNT(*) >= 5`; the API does not reveal a suppressed count or a placeholder row. This is a baseline disclosure control, not differential privacy.

**Query budget:** each authenticated administrator may execute at most 20 daily analytics requests per UTC day. Both daily and weekly analytics consume one unit from the same PostgreSQL-backed per-principal budget. The 21st request returns HTTP 429 before analytics SQL runs. A request consumes one unit even if the analytics query subsequently fails; this prevents repeated probing and expensive retries. Budget rows contain only the principal, UTC date, count and update timestamp. A PostgreSQL concurrency integration suite uses Testcontainers and Maven Surefire: it starts a disposable PostgreSQL 17 container, races 40 requests for one principal and asserts exactly 20 are accepted, then verifies independent principal budgets. Run it with `mvn -B -Dtest=FeedbackAnalyticsQueryBudgetPostgresTest test` from this project directory. Docker must be available to execute this test; CI must provide a Docker-compatible Testcontainers runtime.

Successful reads create metadata-only audit events containing the authenticated administrator, date range and a validated optional `X-Correlation-ID`. Audit events never include feedback comments, ratings, conversation identifiers, prompts or assistant text. If the audit write fails, the request fails rather than returning an unaudited result.

Feedback is subjective and self-selected; use trends for human-led product review, not as factuality labels or automated employment/model-ranking decisions.

## Privacy and abuse controls

- Feedback is bound to the authenticated owner and conversation in SQL; callers cannot supply an owner.
- Only assistant messages can be rated.
- Feedback listing and summaries are owner-scoped.
- Comments are untrusted user input; escape them in any future UI and never inject them into system prompts.
- Apply retention and deletion with the associated conversation lifecycle before production.
- Minimum cohort size plus a per-admin query budget reduces direct exposure and probing but is not a formal anonymity guarantee. It does not prevent collusion or inference from external information; higher-risk use cases require privacy review and potentially differential privacy.

## Interpreting scores

Ratings are subjective product signals, not factuality labels. Segment trends by model/version and feature only in an appropriately authorized analytics layer.

## Research references

- PostgreSQL 17, Date/Time Functions and Operators — `date_trunc` supports week truncation; calculations explicitly convert timestamps to UTC before grouping: https://www.postgresql.org/docs/17/functions-datetime.html
- OWASP Application Security Verification Standard 5.0 — authorization, data protection and logging verification baseline: https://owasp.org/www-project-application-security-verification-standard/
