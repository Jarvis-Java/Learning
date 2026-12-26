# Changelog

## 2026-12-26 — Legal-hold protected conversation retention
- Added ADMIN-only legal-hold placement, active-hold listing and reasoned release APIs.
- Added a partial unique index enforcing one active legal hold per conversation.
- Retention preview distinguishes expired records protected by active holds.
- Retention purge excludes held conversations in its deletion predicate.
- Hold placement, release and purge use SERIALIZABLE transactions to fail closed on concurrent write conflicts.
- Added legal-hold audit events, Postman collection, tests, ADR and operational documentation.
- PostgreSQL concurrency and end-to-end tests remain required; no production deployment is claimed.
