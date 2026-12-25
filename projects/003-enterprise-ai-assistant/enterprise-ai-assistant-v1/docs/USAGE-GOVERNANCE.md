# AI usage governance, rate limiting and audit events

## Rate limiting

Chat, streaming and task-plan requests use an in-process token bucket keyed by authenticated principal and operation. Configure `APP_REQUESTS_PER_MINUTE` (default 20). A request that exceeds the limit receives HTTP 429 with a ProblemDetail response.

This protects a single application instance. It is not a distributed limiter: production deployments with multiple replicas must enforce a shared limit at the API gateway or through Redis-backed rate limiting. The in-memory map resets on restart and should be monitored for growth under high user cardinality.

## Daily token budget

The service estimates tokens as approximately one token per four characters and records estimated input/output usage against a UTC daily principal budget. Configure `APP_DAILY_TOKEN_BUDGET` (default 100000). This estimate is provider/model independent and is not an exact billing measurement. PostgreSQL atomic upsert prevents concurrent requests from bypassing the configured counter.

Usage is charged in stages: input is charged before the model call and output after a successful response. Provider-reported usage metadata should replace the approximation for accurate billing and reconciliation. Streaming currently accounts for submitted input text; streamed completion usage requires provider metadata integration.

## APIs

- `GET /api/v1/usage/me` — authenticated caller's current-day usage.
- `GET /api/v1/admin/usage/top?limit=20` — ADMIN-only current-day leaderboard.
- `GET /api/v1/admin/audit?limit=50` — ADMIN-only recent audit metadata.

## Audit events

The application records metadata-only events for AI chat, streaming and plan requests. Audit records include principal, action, resource identifiers, outcome and correlation ID. Prompts, model completions, uploaded document content, credentials and tokens must never be stored in the audit table.

Protect audit tables with least-privilege database permissions, retention controls and restricted access. For compliance-grade immutable audit, export to a dedicated append-only system or SIEM.

## Configuration

```bash
APP_REQUESTS_PER_MINUTE=20
APP_DAILY_TOKEN_BUDGET=100000
```

## Operational notes

- Monitor HTTP 429 rates, estimated token consumption and provider-reported usage once available.
- Set per-tenant rather than per-user quotas if commercial billing is tenant based.
- Add alert thresholds and a retention/archival job for usage events and audit records.
- Apply the same policies to every model-consuming route when new AI features are added.
- The production profile disables SQL initialization; deploy the new usage/audit DDL through the approved database migration process before deploying this version.
