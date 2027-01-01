# Operations and production hardening

## Runtime profiles

- The default profile is intended for local development and Docker Compose.
- Activate `prod` with `SPRING_PROFILES_ACTIVE=prod` in a deployed environment.
- The production profile deliberately requires database and application credentials to be supplied through environment variables.
- Never commit `.env`, provider API keys, database credentials, or production passwords.

## Required production configuration

| Variable | Purpose |
|---|---|
| `DB_URL` | PostgreSQL JDBC URL |
| `DB_USERNAME`, `DB_PASSWORD` | Database credentials |
| `APP_USERNAME`, `APP_PASSWORD` | HTTP Basic application credentials for this learning deployment |
| `OPENAI_API_KEY` | OpenAI provider key when OpenAI is selected |
| `AI_CHAT_PROVIDER` | `openai` or `ollama` |
| `AI_EMBEDDING_PROVIDER` | `openai` or `ollama` |

For production, replace the single-user HTTP Basic configuration with OIDC/OAuth2 resource-server JWT validation, role/tenant authorization, secret-manager integration and key rotation. Do not expose the application directly to the public internet without a TLS-terminating gateway.

## Observability

Every HTTP response includes `X-Correlation-ID`. A safe client-provided value is propagated; malformed or oversized values are replaced with a generated UUID. Include the MDC field `correlationId` in your logging layout when configuring centralized logging.

Expose only the required Actuator endpoints. Restrict Prometheus scraping to the monitoring network. Never expose environment, configuration-properties, heap-dump or thread-dump endpoints publicly.

## AI safety and data governance

- Treat retrieved documents and tool output as untrusted input.
- Apply authorization before retrieval; the current vector-store example is a shared learning knowledge base and is not a tenant-isolated document store.
- Add malware scanning, content-type verification, OCR limits and document retention policies before accepting arbitrary uploads.
- Keep model tool functions read-only unless the caller is independently authorized for the requested business operation.
- Avoid logging raw prompts, uploaded document contents, credentials or personal data.
- Establish provider retention, residency and contractual controls before sending confidential data to an external model.
- The sample phrase filter is only a demonstration. It is not a prompt-injection security boundary.

## Reliability checklist

- Set connection-pool limits and database backup/restore procedures.
- Configure request, model-call and upload timeouts at the gateway and application layers.
- Add distributed rate limiting and per-user token budgets before multi-user rollout.
- Use retry with backoff only for transient provider failures; avoid blind retries for non-idempotent tools.
- Add PostgreSQL migrations and integration tests before schema changes.
- Validate provider quotas, model availability and embedding dimensions in deployment checks.

## Feedback analytics query-budget retention

Per-administrator daily query counters are deleted at 02:20 UTC after 90 days by default. Configure `app.feedback-analytics.query-budget.retention-days` between 7 and 3650 days and `app.feedback-analytics.query-budget.cleanup-cron` for the maintenance window. The cutoff is exclusive, so the cutoff date and newer rows remain. Cleanup affects only `feedback_analytics_query_budget`; it does not modify feedback, audit, conversation or legal-hold data. Review cleanup logs and retain independent database backups. Concurrent replicas use `FOR UPDATE SKIP LOCKED` so they claim different rows rather than waiting on the same batch.

## Query-budget cleanup telemetry

The scheduled cleanup job publishes low-cardinality Micrometer metrics:

- `feedback.analytics.query_budget.cleanup.runs{outcome="success|failure"}` — completed invocations by outcome.
- `feedback.analytics.query_budget.cleanup.deleted.rows` — cumulative number of deleted counter rows.
- `feedback.analytics.query_budget.cleanup.duration` — invocation duration timer.
- `feedback.analytics.query_budget.cleanup.batches` — total batch statements executed.
- `feedback.analytics.query_budget.cleanup.limited` — invocations that reached the configured work cap.

Scrape these through the existing Prometheus endpoint. Alert on repeated failure outcomes and on the absence of successful runs over the expected daily window. Keep alert labels limited to fixed outcome values; never tag metrics with principal names, dates, SQL, or exception messages. Metrics are process-local and reset on restart, so they are operational signals rather than a durable execution ledger. The job rethrows database failures after recording the failure metric.

## Bounded cleanup

Each delete statement removes at most `APP_FEEDBACK_QUERY_BUDGET_CLEANUP_BATCH_SIZE` rows (default 500; range 1–10000). A run executes at most `APP_FEEDBACK_QUERY_BUDGET_CLEANUP_MAX_BATCHES` statements (default 20; range 1–1000). Every statement is independently committed under normal JDBC autocommit, bounding row locks and transaction/WAL work. If the cap is reached, the job emits a warning and increments `cleanup.limited`; eligible rows may remain for the next scheduled run to recheck. Tune limits against database latency, replication lag and the maintenance-window SLO. PostgreSQL `ctid` is used only within a single statement's candidate/delete operation and is never stored or reused between batches.

### Concurrent PostgreSQL verification

`FeedbackAnalyticsQueryBudgetRetentionPostgresTest` runs the production batch-delete SQL against PostgreSQL 17 using Testcontainers. It holds the first worker's row locks open while a second connection executes the same statement, proving that `SKIP LOCKED` claims a disjoint batch without waiting for the first transaction. The test also verifies that all fixture rows are deleted exactly once.

Run with Docker available:

```bash
mvn -Dtest=FeedbackAnalyticsQueryBudgetRetentionPostgresTest test
```

This test validates database locking semantics, not the complete application tenant-isolation boundary. The application still requires authenticated tenant context and authorization before vector retrieval.

### References

- [Spring Framework task execution and scheduling](https://docs.spring.io/spring-framework/reference/integration/scheduling.html)
- [Micrometer meter concepts](https://docs.micrometer.io/micrometer/reference/concepts/meters.html)
- [PostgreSQL 17 DELETE and bounded batch pattern](https://www.postgresql.org/docs/17/sql-delete.html)
- [PostgreSQL 17 row security policies](https://www.postgresql.org/docs/17/ddl-rowsecurity.html)
