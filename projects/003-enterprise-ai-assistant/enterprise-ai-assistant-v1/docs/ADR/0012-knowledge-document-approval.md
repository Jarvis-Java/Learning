# ADR 0012: Gate RAG publication through document approval

- Status: Accepted
- Date: 2026-12-26

## Context

New document uploads were immediately chunked and added to the vector store. This allowed contributor-controlled content to influence future RAG answers without independent review. OWASP RAG guidance identifies document poisoning, provenance, integrity verification, source allowlists and approval workflows as foundational controls.

## Decision

Add a relational knowledge-document registry with SUBMITTED, APPROVED, REJECTED and PUBLISHED states. Upload endpoints stage extracted text and SHA-256 provenance only. An ADMIN reviewer must approve with a reason; submitter self-approval is denied. Publication is separate and retryable. Vector chunks carry tenant, document, content-hash and publication metadata. Retrieval filters on authenticated tenant and PUBLISHED state; legacy chunks with no publication metadata remain readable during migration.

## Consequences

- Unreviewed content is not added to the new retrieval corpus.
- Reviewer identity and rationale are auditable.
- Duplicate submissions are blocked by a database constraint.
- Approval and vector publication failures are independently observable and retryable.
- Extracted content is stored in PostgreSQL and needs a retention policy.
- Vector delete/add cannot be atomically committed with PostgreSQL.
- The first implementation uses synchronous publication and manual retry, not a durable worker/outbox.
- Legacy documents are grandfathered until a revalidation campaign.

## Alternatives

1. Index immediately and rely only on prompt-injection scanning: rejected because scanners are heuristic and cannot establish source authority.
2. Move ingestion to a separate microservice: rejected because it adds operational complexity without a current scale/team justification.
3. Use only vector metadata as the workflow database: rejected because review state, uniqueness, audit and concurrent transitions need relational constraints.

## References

- https://cheatsheetseries.owasp.org/cheatsheets/RAG_Security_Cheat_Sheet.html
- https://docs.spring.io/spring-ai/reference/rag/vector-store/filters.html
- https://github.com/infiniflow/ragflow
- https://github.com/langgenius/dify
