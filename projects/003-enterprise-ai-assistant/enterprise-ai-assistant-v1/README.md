# Enterprise AI Assistant — Java 25 / Spring AI

A learning-oriented enterprise AI assistant built with Java 25, Spring Boot 4.2.x and Spring AI 2.1.x. The application demonstrates chat, streaming, structured output, Java tool calling, persisted conversations, document ingestion, embeddings, pgvector semantic search and retrieval-augmented generation (RAG).

## Features

- Chat API, SSE streaming and structured task-plan output.
- Optional Java function calling.
- PostgreSQL-backed conversation history with owner-scoped conversation operations.
- Text and PDF ingestion, chunking, embeddings, pgvector similarity search and grounded RAG.
- Per-authenticated-principal knowledge isolation: ingestion writes an opaque tenant key to vector metadata and all search paths apply a matching metadata filter.
- HTTP Basic learning authentication, request validation, ProblemDetail errors and correlation IDs.
- Actuator, Micrometer metrics, Docker Compose and JDK 25 CI workflow.
- Production profile and operational/release documentation.

## Requirements

- JDK 25
- Maven 3.9+
- Docker Desktop / Docker Engine
- OpenAI API key, or a local Ollama installation with compatible chat and embedding models

## Local setup

1. Copy `.env.example` to `.env`; never commit secrets.
2. Start PostgreSQL with pgvector: `docker compose up -d postgres`.
3. Configure environment variables from `.env` in your shell or IntelliJ run configuration.
4. Run `mvn clean verify`.
5. Start with `mvn spring-boot:run`.
6. Health endpoint: `http://localhost:8080/actuator/health`.
7. Import `postman/Enterprise-AI-Assistant.postman_collection.json`.

Local demo credentials are `developer / change-me`; override them before sharing the application. This sample Basic Auth setup is not a production identity solution.

## Knowledge-base isolation

The authenticated principal determines the knowledge namespace. Each document chunk stores a SHA-256 tenant key; text search, PDF ingestion, chat RAG and standalone RAG all use that same principal-scoped filter. Previously ingested shared chunks without tenant metadata must be re-ingested after this change. See [TENANT-ISOLATION.md](docs/TENANT-ISOLATION.md).

## APIs

- `POST /api/v1/chat`
- `GET /api/v1/chat/stream?message=...`
- `POST /api/v1/chat/plan`
- `GET /api/v1/conversations`
- `GET /api/v1/conversations/{id}/messages`
- `DELETE /api/v1/conversations/{id}`
- `POST /api/v1/knowledge/text`
- `POST /api/v1/knowledge/pdf`
- `GET /api/v1/knowledge/search?query=...`
- `POST /api/v1/rag/ask`

## Security and production limitations

Tenant scoping in this iteration is based on the authenticated principal and Spring AI vector metadata filters. It is not a complete enterprise identity/authorization system. Production should use OIDC/JWT with a trusted tenant claim, immutable tenant IDs, external secret management, distributed rate limits and token budgets, document malware scanning, retention/deletion workflows, and security/load/model evaluation. The prompt-safety phrase filter is illustrative and cannot guarantee prompt-injection prevention.

See [docs/OPERATIONS.md](docs/OPERATIONS.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), [docs/TENANT-ISOLATION.md](docs/TENANT-ISOLATION.md) and [docs/RELEASE-CHECKLIST.md](docs/RELEASE-CHECKLIST.md).

## Build and test

```bash
mvn clean verify
```

The CI workflow runs this command with JDK 25 and a PostgreSQL/pgvector service. Model-backed endpoints require a configured provider and are not called by unit tests.
