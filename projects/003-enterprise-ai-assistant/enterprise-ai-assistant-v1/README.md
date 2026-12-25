# Enterprise AI Assistant — Java 25 / Spring AI

A learning-oriented enterprise AI assistant built with Java 25, Spring Boot 4.2.x and Spring AI 2.1.x. It demonstrates chat, streaming, structured output, Java tool calling, persisted conversations, document ingestion, embeddings, pgvector semantic search and retrieval-augmented generation (RAG).

## Features

- Chat API, SSE streaming and structured task-plan output.
- Optional Java function calling.
- PostgreSQL-backed conversation history with owner-scoped operations.
- Text/PDF ingestion, chunking, embeddings, pgvector search and grounded RAG.
- Per-authenticated-principal knowledge isolation using an opaque SHA-256 tenant key and mandatory vector metadata filters.
- Stateless HTTP Basic for local learning and JWT/OIDC resource-server authentication for enterprise identity-provider integration.
- Role-based access: USER for application APIs and ADMIN for reserved admin routes.
- Request validation, ProblemDetail errors, correlation IDs, Actuator, Micrometer and Docker Compose.
- JDK 25 CI and production profile.

## Requirements

- JDK 25
- Maven 3.9+
- Docker Desktop / Docker Engine
- OpenAI API key, or local Ollama with compatible chat and embedding models

## Local setup

1. Copy `.env.example` to `.env`; never commit secrets.
2. Start PostgreSQL: `docker compose up -d postgres`.
3. Configure environment variables in your shell or IntelliJ run configuration.
4. Run `mvn clean verify`.
5. Start with `mvn spring-boot:run`.
6. Health endpoint: `http://localhost:8080/actuator/health`.
7. Import `postman/Enterprise-AI-Assistant.postman_collection.json`.

Basic Auth is the default local mode. Demo credentials are `developer / change-me`; override them before sharing the application.

## Enterprise JWT mode

The application acts as an OAuth2 Resource Server; it validates tokens issued by an external OIDC provider and does not issue tokens or implement user registration. Activate `prod`, configure `JWT_ISSUER_URI`, and use `APP_SECURITY_MODE=jwt`. The roles claim defaults to `roles` and maps to Spring Security authorities. All application APIs require USER; `/api/v1/admin/**` requires ADMIN. See [AUTHENTICATION-RBAC.md](docs/AUTHENTICATION-RBAC.md) for the token contract, issuer configuration, audience-validation follow-up and verification checklist.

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

## Security boundaries

JWT mode validates issuer and signature through Spring Security's issuer/JWK support. Explicit API audience validation must be configured for the selected identity provider before production. Role claim names and formats must match the provider's access-token contract. Tenant identity currently uses the authenticated principal name; for multi-issuer deployments use a composite immutable identity. Basic Auth is for local learning only.

See [docs/AUTHENTICATION-RBAC.md](docs/AUTHENTICATION-RBAC.md), [docs/TENANT-ISOLATION.md](docs/TENANT-ISOLATION.md), [docs/OPERATIONS.md](docs/OPERATIONS.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/RELEASE-CHECKLIST.md](docs/RELEASE-CHECKLIST.md).

## Build and test

```bash
mvn clean verify
```

Model-backed endpoints require a configured provider and are not called by unit tests.
