# Enterprise AI Assistant — Java 25 / Spring AI

A learning-oriented enterprise AI assistant built with Java 25, Spring Boot 4.2.x and Spring AI 2.1.x.

## Features

- Chat, SSE streaming, structured task plans and Java tool calling.
- PostgreSQL conversation persistence.
- Text/PDF ingestion, embeddings, pgvector semantic search and grounded RAG.
- Per-principal vector retrieval isolation.
- Local HTTP Basic and external OIDC/JWT resource-server authentication with USER/ADMIN roles.
- Per-principal AI request rate limiting and daily estimated token budgets.
- Metadata-only audit events with correlation IDs.
- Per-user usage endpoint and ADMIN usage leaderboard.
- ProblemDetail API errors, Actuator, Micrometer, Docker Compose and JDK 25 CI.
- Owner-scoped feedback ratings and quality summaries.
- Conversation export, retention governance and legal-hold protection.
- Knowledge document provenance, maker-checker approval, rejection, publication and retryable vector indexing.

## Requirements and setup

Requires JDK 25, Maven 3.9+, Docker and an OpenAI key or configured Ollama models.

1. Copy `.env.example` to `.env`; do not commit secrets.
2. Start PostgreSQL: `docker compose up -d postgres`.
3. Configure environment variables in IntelliJ or your shell.
4. Run `mvn clean verify`.
5. Run `mvn spring-boot:run`.
6. Check `http://localhost:8080/actuator/health`.

Local Basic Auth defaults are `developer / change-me`; change them before sharing. For production use, configure JWT mode and a trusted OIDC issuer.

## Governance

Configure `APP_REQUESTS_PER_MINUTE` (default 20) and `APP_DAILY_TOKEN_BUDGET` (default 100000). The token counter uses a documented character-based estimate, not exact provider billing tokens. Usage endpoints:

- `GET /api/v1/usage/me` — current principal's usage.
- `GET /api/v1/admin/usage/top?limit=20` — ADMIN-only daily usage leaderboard.

Rate limiting is process-local and resets on restart. Multi-replica production deployments must use a shared gateway or Redis-backed limiter. Audit events store metadata only, never prompts or model output. See [docs/USAGE-GOVERNANCE.md](docs/USAGE-GOVERNANCE.md).

## Security documentation

See [docs/AUTHENTICATION-RBAC.md](docs/AUTHENTICATION-RBAC.md), [docs/TENANT-ISOLATION.md](docs/TENANT-ISOLATION.md), [docs/OPERATIONS.md](docs/OPERATIONS.md), [docs/THREAT-MODEL.md](docs/THREAT-MODEL.md) and [docs/RELEASE-CHECKLIST.md](docs/RELEASE-CHECKLIST.md).

## Feedback and quality signals

The API supports owner-scoped ratings on assistant messages. See [docs/FEEDBACK-AND-QUALITY.md](docs/FEEDBACK-AND-QUALITY.md) and import `postman/feedback-api.postman_collection.json` for examples. Feedback is subjective and must not be treated as a factuality label.

## Privacy, export and retention

Conversation export, configurable retention, and legal-hold protection are documented in [docs/DATA-PORTABILITY.md](docs/DATA-PORTABILITY.md), [docs/RETENTION-GOVERNANCE.md](docs/RETENTION-GOVERNANCE.md) and [docs/LEGAL-HOLD-GOVERNANCE.md](docs/LEGAL-HOLD-GOVERNANCE.md).

## Knowledge source governance

New text and PDF uploads are staged for review and are not searchable until an ADMIN reviewer approves them. Self-approval is blocked, decisions require a reason, and publication failures remain retryable. See [docs/KNOWLEDGE-GOVERNANCE.md](docs/KNOWLEDGE-GOVERNANCE.md) and import [postman/knowledge-governance.postman_collection.json](postman/knowledge-governance.postman_collection.json).

## Research and implementation status

This increment follows OWASP RAG security guidance for provenance, integrity, approval and retrieval access boundaries, and Spring AI metadata filtering. It is an educational reference implementation, not a certified production service. See [docs/KNOWLEDGE-GOVERNANCE.md](docs/KNOWLEDGE-GOVERNANCE.md) for sources, trade-offs and known gaps.
