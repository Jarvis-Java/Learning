# Knowledge source governance

## Business problem and personas

Enterprise RAG turns documents into persistent embeddings that influence future answers and agent actions. Immediate indexing of arbitrary uploads lets unreviewed or poisoned content enter the retrieval corpus.

- **Knowledge contributor (USER):** submits text/PDF and sees only their own submissions.
- **Knowledge reviewer (ADMIN):** reviews submissions, approves/rejects with a reason and retries failed publication.
- **AI consumer:** retrieves only published chunks, plus pre-existing legacy chunks without publication metadata.

## Workflow

SUBMITTED -> APPROVED -> PUBLISHED, or SUBMITTED -> REJECTED. The submitter cannot review their own item. Terminal states cannot be reopened. Approval is persisted before vector publication; a failed vector write leaves the item APPROVED and retryable.

## API

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | /api/v1/knowledge/text | USER | Submit text |
| POST | /api/v1/knowledge/pdf | USER | Extract PDF and submit |
| GET | /api/v1/knowledge/governance/mine | USER | List own submissions |
| GET | /api/v1/admin/knowledge/review-queue | ADMIN | Review queue |
| POST | /api/v1/admin/knowledge/{id}/decision | ADMIN | Approve/reject |
| POST | /api/v1/admin/knowledge/{id}/publish | ADMIN | Retry publication |
| GET | /api/v1/knowledge/search | USER | Search published tenant content |

Review request: {"decision":"APPROVE","reason":"Source owner verified; document is within approved knowledge scope."}

The authenticated principal is taken from Spring Security, never from request data.

## Integrity, concurrency and retrieval

- SHA-256 is calculated over extracted UTF-8 text and verified again immediately before publication.
- Duplicate content per owner is blocked by a unique database index.
- Review and publication lock the row and use SERIALIZABLE isolation.
- Vector chunks carry tenant key, document ID, content hash, content type and publication state.
- Re-publication deletes existing chunks for the stable document ID before adding the current chunk set.
- Retrieval filters on authenticated tenant and PUBLISHED state. Legacy chunks with no publication metadata remain searchable for migration compatibility.

## Security and privacy

Admin review endpoints require ROLE_ADMIN. Contributors list only their own records. A submitter cannot approve their own content. Audit events contain metadata only, not extracted text or prompts.

Extracted content is stored in PostgreSQL while awaiting review and remains available after publication to support re-indexing. Treat it as sensitive data: configure encryption, access controls, backup protection and a deployment-specific retention schedule. A SHA-256 digest proves byte-level consistency only; it does not prove that content is benign.

## Failure handling and trade-offs

The relational database and vector store do not share a distributed transaction. Approval commits first; publication is separate and retryable. Vector replacement is idempotent by document ID but is not atomic to readers during delete/add. For larger deployments, use an outbox-backed worker, durable publication lease, retries, dead-letter handling and an atomic index alias/swap where supported.

This increment uses synchronous publication and an explicit admin retry endpoint. Malware scanning, signed provenance manifests, OCR, source connectors, reviewer groups, document version supersession and background retry are not implemented.

## Success criteria

- New public upload paths do not index documents before approval.
- Every review records reviewer, reason, timestamp and audit metadata.
- Self-approval is rejected.
- Duplicate content per owner is rejected.
- New submitted/rejected documents are absent from vector retrieval.
- Publication failures remain approved and retryable.

## Research references

- OWASP RAG Security Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/RAG_Security_Cheat_Sheet.html
- OWASP LLM01:2026 Prompt Injection: https://genai.owasp.org/llm2026/llm012026-prompt-injection/
- OWASP LLM05:2026 Data and Model Poisoning: https://genai.owasp.org/llm2026/llm052026-data-and-model-poisoning/
- OWASP LLM09:2026 Vector and Embedding Weaknesses: https://genai.owasp.org/llm2026/llm092026-vector-and-embedding-weaknesses/
- Spring AI metadata filters: https://docs.spring.io/spring-ai/reference/rag/vector-store/filters.html
- Spring AI vector store API: https://docs.spring.io/spring-ai/reference/api/vectordbs.html
- RAGFlow (Apache-2.0, active RAG engine; studied for ingestion and dataset lifecycle concepts): https://github.com/infiniflow/ragflow
- Dify (license has additional multi-tenant and branding conditions; product reference only, no code reused): https://github.com/langgenius/dify

No third-party source code is copied or adapted in this increment.

## Bounded review queue

The administrator review queue uses keyset pagination rather than offset pagination.

GET /api/v1/admin/knowledge/review-queue?limit=50

The response contains items and an opaque nextCursor. Pass the cursor unchanged to retrieve the next page:

GET /api/v1/admin/knowledge/review-queue?limit=50&cursor=<nextCursor>

- limit defaults to 50 and is restricted to 1–100.
- Results are ordered by submitted_at DESC, id DESC; the UUID is a deterministic tie-breaker when submissions share a timestamp.
- The next-page predicate uses the submitted_at/id keyset, avoiding growing OFFSET scans.
- A cursor is a navigation position only. It does not grant access; the endpoint remains ADMIN-only.
- Malformed or oversized cursors return HTTP 400. Clients must treat the cursor as opaque and must not edit or construct it.
- Queue membership is live: a document approved between page requests disappears from subsequent results. Pagination is not a long-lived database snapshot.

The query fetches at most 101 rows for a page size of 100 and returns no more than 100 items. This bounds database and response work for the administrator workflow.

The cursor contains a timestamp and document UUID encoded for transport, not confidential data or an authorization claim. It is not signed because changing it cannot bypass ADMIN authorization or the fixed SUBMITTED status predicate. Do not log cursor values.

## Research for pagination

- [OWASP ASVS 5.0.0](https://asvs.owasp.org/) — published 30 May 2025; use as a testable application-security requirements baseline.
- [PostgreSQL row and tuple comparisons](https://www.postgresql.org/docs/current/functions-comparisons.html) — tuple comparison semantics used by the keyset predicate.
- [Spring Data scrolling and keyset retrieval](https://docs.spring.io/spring-data/commons/reference/repositories/scrolling.html) — keyset pagination trade-offs and stable sort requirements.
- [OWASP API Security Project](https://owasp.org/www-project-api-security/) — authorization and resource-consumption risks for exposed APIs.

This increment does not claim a stable snapshot across pages and does not change document approval or vector publication semantics.

