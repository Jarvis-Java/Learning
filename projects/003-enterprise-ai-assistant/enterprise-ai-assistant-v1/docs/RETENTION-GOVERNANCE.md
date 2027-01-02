# Retention governance

## Configuration

Set `APP_CONVERSATION_RETENTION_DAYS` to a value from 30 through 3650 (default
180). The cutoff is evaluated in UTC using `conversations.updated_at`; a
conversation is eligible only when it has not been updated within the configured
period. Deleting a conversation cascades to its messages and linked feedback.

## Admin endpoints

Both endpoints require an authenticated principal with the `ADMIN` role.

- `GET /api/v1/admin/privacy/retention/preview` reports the cutoff and eligible
  conversation/message counts without returning message content.
- `POST /api/v1/admin/privacy/retention/purge` deletes eligible conversations.

Purge requires the exact JSON confirmation value
`{"confirmation":"PURGE_EXPIRED_CONVERSATIONS"}`. The operation is transactional
and writes a metadata-only audit event. Review the preview immediately before
purging. Active legal holds are enforced by the database query predicate. See [LEGAL-HOLD-GOVERNANCE.md](LEGAL-HOLD-GOVERNANCE.md) for placement, release, evidence retention and concurrency controls.

## Operational controls

- Configure a separate admin account with a unique secret; do not reuse the
  regular application account.
- Keep admin credentials in a secret manager, never in source control.
- Start with a conservative retention period and test on synthetic data.
- Coordinate with document/vector retention and backup expiry policies; this
  endpoint only governs conversation rows.
- Review audit events after every purge. Restrict access to the audit store.
- This is an operational control, not a statement of legal compliance.
