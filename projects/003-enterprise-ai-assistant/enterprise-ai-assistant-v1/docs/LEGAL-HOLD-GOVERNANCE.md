# Legal-hold governance

## Purpose
A retention purge must not delete a conversation subject to an active legal, regulatory, investigation or records-preservation hold. This increment adds explicit administrator-managed holds and makes retention preview and purge hold-aware.

## API (ADMIN role)
- `GET /api/v1/admin/privacy/legal-holds?limit=100`: list active holds (limit 1–200).
- `POST /api/v1/admin/privacy/legal-holds`: place a hold. Required fields: conversationId, reason and legalReference.
- `POST /api/v1/admin/privacy/legal-holds/{holdId}/release`: release a hold with a required releaseReason.
- Existing retention preview now returns `conversationsProtectedByLegalHold`.
- Existing retention purge excludes all conversations with an active hold.

The authenticated principal is the actor; clients cannot nominate a different actor. Hold placement locks the conversation row before inserting. A partial unique index guarantees at most one active hold per conversation. Release is conditional on the hold still being active. Repeated release returns 404 rather than silently changing history.

## Evidence and data lifecycle
Hold records deliberately have no cascading foreign key to conversations. This retains the hold/release evidence after a conversation is eventually purged. A released hold remains as historical metadata. Reasons and legal references are operational metadata; do not put privileged legal advice, full case documents or personal data in these fields.

The database transaction records the hold mutation and metadata-only audit event together. The retention deletion predicate checks active holds in the same SQL statement as deletion. The application uses a row lock when placing holds to serialize placement against concurrent deletion attempts.

## Operational controls
- Restrict ADMIN role assignment and use a dedicated administrative identity.
- Verify hold scope with legal/compliance before placement or release.
- Release requires an explicit reason and is auditable.
- Export and backup retention are separate systems; this API does not delete object-storage files, vector embeddings, provider-side logs or backups.
- This feature is not a legal-compliance certification. Define jurisdiction-specific retention and litigation-hold procedures with counsel.

## Verification limitations
Unit tests cover controller delegation and DTO behavior. PostgreSQL concurrency, schema initialization, retention purge under concurrent hold placement, and full Spring Security integration must be verified in CI with PostgreSQL/Testcontainers before production use.

## Standards and implementation references
- [OWASP ASVS 5.0](https://asvs.owasp.org/) — authorization, auditability and secure administrative operations.
- [OWASP API Security Top 10](https://owasp.org/www-project-api-security/) — function-level authorization and input validation.
- [NIST SSDF SP 800-218](https://csrc.nist.gov/pubs/sp/800/218/final) — secure development and verification practices.
- [PostgreSQL transaction isolation](https://www.postgresql.org/docs/current/transaction-iso.html) — SERIALIZABLE behavior and serialization failures.
- [Spring transaction management](https://docs.spring.io/spring-framework/reference/data-access/transaction.html) — transaction boundaries and isolation configuration.

## Failure behavior
Placement, release and purge use SERIALIZABLE transactions. A PostgreSQL serialization failure is intentionally surfaced as a failed operation rather than retried blindly; callers may safely retry after refreshing the hold and retention preview. Validate this behavior using concurrent PostgreSQL integration tests before release.
