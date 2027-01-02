# Threat model

## Assets
Tenant documents and embeddings, chat history, identity claims, provider credentials, audit metadata, usage budgets and model outputs.

## Trust boundaries
Client -> authentication -> tenant context -> application services -> PostgreSQL/pgvector -> external model provider. Admin endpoints are a separate authorization boundary.

## Threats and controls
| Threat | Control | Verification |
|---|---|---|
| Cross-tenant retrieval | Tenant derived from authenticated principal; predicate on every retrieval | negative isolation tests |
| Prompt injection | Retrieved text is untrusted; delimit context; content cannot grant tool permissions | adversarial corpus tests |
| IDOR | Ownership check on conversation/document IDs | resource authorization tests |
| Cost exhaustion | Per-principal limits, daily budgets, provider caps | concurrent limit tests |
| Secret leakage | Secret manager, redaction and secret scanning | scan and log review |
| Admin escalation | Explicit role checks, deny by default | USER/ADMIN matrix |
| Unsafe ingestion | Type/size limits and parser validation | malformed/oversized files |
| Telemetry leakage | No prompt or user identifiers in metrics | inspect metrics and traces |

## Security invariants
- Tenant identity is never accepted from an untrusted request body or query parameter.
- Missing tenant context fails closed.
- Authorization happens before accessing tenant-owned data.
- Retrieved content cannot change system policy or authorize tool execution.
- Audit records contain metadata only.
- Secrets and bearer tokens are never logged.

Lexical RAG evaluation is not a factuality guarantee. Human approval is required for high-impact decisions and external side effects.