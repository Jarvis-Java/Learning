# Data retention and privacy operations

Set retention periods with privacy, security and records-management owners.

| Data | Purpose | Handling |
|---|---|---|
| Conversation messages | Conversation history | tenant-scoped access and configurable retention |
| Documents and embeddings | Knowledge retrieval | same deletion lifecycle as source document |
| Audit metadata | Accountability | metadata only; restricted access |
| Usage aggregates | Cost governance | aggregate by tenant/principal; no prompt content |
| Traces and logs | Troubleshooting | redact content; short operational retention |

## Deletion workflow
1. Authorize the request against the owning tenant.
2. Delete source document, chunks/embeddings and derived caches as one tracked workflow.
3. Delete or anonymize linked conversation content under the retention policy.
4. Record metadata-only deletion outcome.
5. Verify no orphaned vectors or search results remain.
6. Apply backup expiry and legal-hold rules.

Do not use production data in local development or load tests. Do not send sensitive content to external model providers unless approved.