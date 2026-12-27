# Changelog

## 1.1.1 - 2026-12-27

- Suppressed daily feedback analytics buckets with fewer than five ratings using PostgreSQL HAVING.
- Added metadata-only audit events for successful administrator analytics reads.
- Validated correlation IDs and documented residual inference risks.

## 1.1.0 - 2026-12-26

- Added governance review workflow for uploaded knowledge documents.
- Added source SHA-256 provenance, duplicate detection, maker-checker review and publication retry.
- Added vector metadata and retrieval filters so new unapproved documents are not searchable.
- Added contributor/admin Postman collection, architecture decision and operational documentation.

## 1.0.1 - 2026-12-26

- Added ADMIN-only legal-hold placement, active-hold listing and reasoned release APIs.
- Added a partial unique index enforcing one active legal hold per conversation.
- Retention preview distinguishes expired records protected by active holds.
- Retention purge excludes held conversations in its deletion predicate.
- Hold placement, release and purge use SERIALIZABLE transactions to fail closed on concurrent write conflicts.
- Added legal-hold audit events, Postman collection, tests, ADR and operational documentation.

## Previous increments

- Conversation export and retention governance.
- Feedback signals, usage governance, audit, observability and hybrid RAG retrieval.
