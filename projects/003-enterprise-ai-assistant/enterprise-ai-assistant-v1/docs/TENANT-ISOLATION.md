# Tenant-scoped knowledge retrieval

## Behaviour

Each authenticated application principal is converted to a deterministic SHA-256 tenant key. The raw username is not written into vector metadata. Every text/PDF ingestion stores this key on every chunk, and every semantic search applies a Spring AI vector-store metadata filter for the authenticated principal.

The chat RAG path and the standalone RAG endpoint both pass the authenticated principal into retrieval. The caller cannot select another tenant through a request parameter.

## API changes

The routes remain the same:

- `POST /api/v1/knowledge/text`
- `POST /api/v1/knowledge/pdf`
- `GET /api/v1/knowledge/search?query=...`
- `POST /api/v1/rag/ask`

Authentication is required. The authenticated Basic Auth username determines the knowledge namespace.

## Existing data migration

Previously ingested chunks do not have `tenantKey` metadata and therefore will not appear in tenant-filtered searches. Re-ingest those documents under the intended user account. Do not bulk-assign old shared documents to a user unless their ownership has been verified.

## Important security boundary

This is per-principal isolation for the current single-user-per-credential HTTP Basic learning setup. A production multi-tenant deployment should use a trusted tenant claim from a validated OIDC/JWT token, map that claim to an immutable internal tenant ID, and enforce authorization at both the application and data layers. Never accept a tenant ID from an untrusted request body or query parameter.

The filter depends on the configured vector store supporting Spring AI metadata filter expressions. Integration tests against the actual pgvector instance are required before production rollout.
