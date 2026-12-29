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

- `GET /api/v1/admin/feedback/query-budget` — reads only the caller's UTC-day counter.
- `GET /api/v1/admin/feedback/daily?from=YYYY-MM-DD&to=YYYY-MM-DD` — daily aggregate rows.
- `GET /api/v1/admin/feedback/weekly?from=YYYY-MM-DD&to=YYYY-MM-DD` — Monday-anchored UTC weekly aggregates.
- `GET /api/v1/admin/feedback/export?from=YYYY-MM-DD&to=YYYY-MM-DD&grain=DAILY|WEEKLY` — downloads the selected aggregate as UTF-8 CSV; grain defaults to WEEKLY.

All administrator endpoints require ROLE_ADMIN. The principal is derived from Spring Security; no principal can be supplied by the caller. Daily and weekly requests and CSV exports consume one unit from the shared per-administrator UTC-day budget. Budget status reads do not consume a unit.

Daily analytics returns response count, average rating, positive (4–5) and negative (1–2) counts, and positive rate. Ratings of 3 are neutral and included in the denominator. Weekly analytics returns the same measures grouped into Monday-anchored UTC weeks. The requested date range is inclusive; the first and last week may therefore be partial weeks. Week boundaries are calculated in PostgreSQL after explicit UTC conversion.

**Small-cohort suppression:** a daily or weekly row is returned only when at least five ratings contributed to that bucket. Smaller groups are omitted in PostgreSQL using `HAVING COUNT(*) >= 5`; the API does not reveal a suppressed count or placeholder row. This is a baseline disclosure control, not differential privacy.

**Query budget:** each authenticated administrator may execute at most 20 daily analytics requests per UTC day. PostgreSQL atomically increments the per-principal counter across application replicas. The 21st request returns HTTP 429 before analytics SQL runs. A request consumes one unit even if the analytics query subsequently fails; this prevents repeated probing and expensive retries. Budget rows contain only the principal, UTC date, count and update timestamp. A PostgreSQL concurrency integration suite uses Testcontainers and Maven Surefire; Docker must be available to execute it.

Successful reads create metadata-only audit events containing the authenticated administrator, operation, date range and a validated optional `X-Correlation-ID`. Audit events never include feedback comments, ratings, conversation identifiers, prompts, assistant text or CSV contents. If the audit write fails, the request fails rather than returning an unaudited result.

## CSV export contract

The export contains only aggregate columns: `period_start`, `responses`, `average_rating`, `positive_responses`, `negative_responses`, and `positive_rate`. Decimal values use four fractional digits and a locale-independent decimal point. No feedback comments, prompts, response text, conversation identifiers or administrator identifiers are exported.

The same inclusive 90-day range validation and SQL-level minimum cohort of five apply to both resolutions. Small cohorts are omitted rather than represented by placeholder rows. Exports use an attachment filename, `Cache-Control: no-store`, and `X-Content-Type-Options: nosniff`.

Example:

```http
GET /api/v1/admin/feedback/export?from=2026-12-01&to=2026-12-26&grain=WEEKLY
Accept: text/csv
Authorization: Bearer <admin-access-token>
```

## Privacy and abuse controls

- Feedback is bound to the authenticated owner and conversation in SQL; callers cannot supply an owner.
- Only assistant messages can be rated.
- Feedback listing and summaries are owner-scoped.
- Comments are untrusted user input; escape them in any future UI and never inject them into system prompts.
- Apply retention and deletion with the associated conversation lifecycle before production.
- Minimum cohort size plus a per-admin query budget reduces direct exposure and probing but is not a formal anonymity guarantee. It does not prevent collusion or inference from external information; higher-risk use cases require privacy review and potentially differential privacy.

## Interpreting scores

Ratings are subjective product signals, not factuality labels. Use trends for human-led product review, not automated employment/model-ranking decisions.

## Research references

- PostgreSQL 17, Date/Time Functions and Operators: https://www.postgresql.org/docs/17/functions-datetime.html
- OWASP Application Security Verification Standard 5.0: https://owasp.org/www-project-application-security-verification-standard/
- OWASP API Security Top 10: https://owasp.org/API-Security/
