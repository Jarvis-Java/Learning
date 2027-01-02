# ADR 0011: Legal holds protect conversation retention

- Status: Proposed for review
- Date: 2026-12-26

## Context
The existing explicit retention purge can delete all expired conversations. Its documentation identified legal holds as an unresolved operational responsibility. A destructive purge must enforce holds in the database predicate rather than relying on an operator remembering an external list.

## Decision
Add a dedicated legal-hold history table, one active hold per conversation, ADMIN-only placement/list/release endpoints and metadata-only audit events. Retention preview separates held expired conversations from eligible conversations. Purge uses a SQL NOT EXISTS predicate against active holds. Hold placement locks the target conversation row. Hold history is retained after conversation deletion.

## Trade-offs
- A single active hold per conversation simplifies the operational contract; multiple concurrent matters must be represented in the reason/reference or supported in a future multi-hold model.
- The legal-hold table intentionally has no cascading foreign key so released evidence survives purge. This creates orphaned conversation identifiers by design.
- Database row locking plus a predicate-aware delete narrows races, but concurrency behavior must be tested against the selected PostgreSQL isolation level.
- Document, vector, object-storage and backup retention are not covered by this conversation-only control.

## Consequences
Purge now protects active holds at the database boundary. Administrators gain auditable hold placement and release. This remains a technical control, not legal advice or a compliance attestation.

## References
- PostgreSQL transaction isolation: https://www.postgresql.org/docs/current/transaction-iso.html
- OWASP ASVS 5.0: https://asvs.owasp.org/
- OWASP API Security: https://owasp.org/www-project-api-security/
- NIST SSDF: https://csrc.nist.gov/pubs/sp/800/218/final
