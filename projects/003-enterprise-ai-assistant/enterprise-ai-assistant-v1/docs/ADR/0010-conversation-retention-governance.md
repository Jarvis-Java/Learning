# ADR 0010: Explicit admin-controlled conversation retention

- Status: Accepted
- Date: 2026-12-25

## Context

Conversation data needs a configurable lifecycle. Automatic background deletion
without a review step is difficult to operate safely and can conflict with legal
holds.

## Decision

Provide an ADMIN-only preview endpoint and an explicit purge endpoint. Retention
is configured in days (30–3650), evaluated against the conversation's last update
in UTC, and purge requires an exact confirmation token. The deletion and metadata
audit event share a transaction.

## Consequences

- Operators can inspect the deletion scope before execution.
- Purge is deliberate rather than scheduled automatically.
- Conversation deletion cascades to messages and assistant feedback.
- Legal holds are implemented by ADR 0011 and must be verified under PostgreSQL concurrency tests.
- Document/vector deletion and backup expiry remain separate deployment responsibilities.
