# Feedback analytics query-budget API

Administrators can inspect their own remaining daily analytics allowance without consuming a query.

## Endpoints

- `GET /api/v1/admin/feedback/query-budget` — reads only the caller's UTC-day counter.
- `GET /api/v1/admin/feedback/daily?from=YYYY-MM-DD&to=YYYY-MM-DD` — daily aggregate rows.
- `GET /api/v1/admin/feedback/weekly?from=YYYY-MM-DD&to=YYYY-MM-DD` — Monday-anchored UTC weekly aggregates.
- `GET /api/v1/admin/feedback/export?from=YYYY-MM-DD&to=YYYY-MM-DD&grain=DAILY|WEEKLY` — downloads the selected aggregate as UTF-8 CSV; grain defaults to WEEKLY.

All analytics endpoints require ROLE_ADMIN. The principal is derived from Spring Security; no principal can be supplied by the caller. Each analytics read or export consumes one unit from the shared per-administrator UTC-day budget. Budget status reads do not consume a unit.

## CSV export contract

The export contains only aggregate columns: `period_start`, `responses`, `average_rating`, `positive_responses`, `negative_responses`, and `positive_rate`. Decimal values use four fractional digits and a locale-independent decimal point. No feedback comments, prompts, response text, conversation identifiers or administrator identifiers are exported.

The same inclusive 90-day range validation and SQL-level minimum cohort of five apply to both resolutions. Small cohorts are omitted rather than represented by placeholder rows. Exports use an attachment filename, `Cache-Control: no-store`, and `X-Content-Type-Options: nosniff`. A metadata-only audit event records the administrator, grain, date range and validated optional correlation ID; the CSV body is never audited.

Example:

```http
GET /api/v1/admin/feedback/export?from=2026-12-01&to=2026-12-26&grain=WEEKLY
Accept: text/csv
Authorization: Bearer <admin-access-token>
```

## Privacy and interpretation

Small-cohort suppression is a baseline disclosure control, not differential privacy. Feedback is subjective and self-selected; use trends for human-led product review, not as factuality labels or automated employment/model-ranking decisions.

## Research references

- PostgreSQL 17, Date/Time Functions and Operators: https://www.postgresql.org/docs/17/functions-datetime.html
- OWASP Application Security Verification Standard 5.0: https://owasp.org/www-project-application-security-verification-standard/
- OWASP API Security Top 10: https://owasp.org/API-Security/
