# ADR 0016: Retention of feedback analytics query-budget counters

- Status: Accepted
- Date: 2026-12-30

## Context

The per-administrator daily query-budget table is append-only by UTC day. Without cleanup, it grows indefinitely even though counters older than the operational investigation window are no longer needed to enforce the current day's limit.

## Decision

Delete counters older than a configurable retention period (default 90 days) using a UTC scheduled job at 02:20. Retention is constrained to 7–3650 days. The predicate is strictly `usage_day < cutoff`, preserving the cutoff day and all newer counters. A dedicated date index supports cleanup without changing the primary key used by atomic budget upserts.

The cleanup deletes only operational counters. It does not delete feedback, audit events, conversations, or legal-hold data.

## Operations and safeguards

- Override with `APP_FEEDBACK_ANALYTICS_QUERY_BUDGET_RETENTION_DAYS` only if the deployment maps that environment variable to the property, or set the Spring property directly.
- Override schedule with `app.feedback-analytics.query-budget.cleanup-cron`.
- Monitor the structured cleanup log for deleted row count and cutoff date.
- Database backup and restore remain required; retention is not a backup strategy.
- The job is safe to run repeatedly because rows before the cutoff are removed idempotently.

## Consequences

The table has bounded historical growth. Operators retain 90 days by default for troubleshooting. Multi-replica deployments may run the same cleanup concurrently; the delete predicate is idempotent, though duplicate execution may add database work. If that becomes material, move scheduling to a single controlled maintenance worker or add a PostgreSQL advisory lock.

## References

- Spring Framework, Task Execution and Scheduling: https://docs.spring.io/spring-framework/reference/integration/scheduling.html
- PostgreSQL 17, Indexes on columns used by query predicates: https://www.postgresql.org/docs/17/indexes-intro.html
- PostgreSQL 17, CREATE INDEX: https://www.postgresql.org/docs/17/sql-createindex.html
