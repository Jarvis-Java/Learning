# Enterprise AI Assistant — V1 Full Project

A single integrated Java 25 + Spring Boot 4.2.1 + Spring AI 2.1.1 learning application. It includes chat, streaming, structured output, Java tool calling, persisted conversations, text/PDF ingestion, embeddings, pgvector semantic search, RAG, HTTP Basic security, validation, API error handling, Actuator and Micrometer metrics.

> **Compatibility:** Spring AI 2.1.x requires Spring Boot 4.2.x and Java 17+. This project targets Java 25. For Spring Boot 3.5.x use Spring AI 1.1.x instead; do not mix those release trains.

## Features

| Capability | Included implementation |
|---|---|
| Chat | `POST /api/v1/chat` |
| Streaming | `GET /api/v1/chat/stream` (SSE) |
| Structured output | `POST /api/v1/chat/plan` -> `TaskPlan` record |
| Tool calling | Optional demo order lookup and India time tools |
| Conversation memory | PostgreSQL history, owner-scoped list/read/delete |
| Embeddings/vector store | Spring AI embedding model + pgvector |
| RAG | Text/PDF ingestion, chunking, semantic search, grounded Q&A |
| Security | Configurable HTTP Basic authentication |
| Validation/errors | Jakarta validation + ProblemDetail handler |
| Observability | Actuator, Micrometer, Prometheus endpoint |
| Local infrastructure | Docker Compose PostgreSQL with pgvector |

## Prerequisites

- JDK 25 (set IntelliJ Project SDK and Maven importer JDK to 25)
- Maven 3.9+
- Docker Desktop or PostgreSQL 17 with pgvector
- An OpenAI API key **or** local Ollama installation with chat and embedding models

## Run locally

1. Copy `.env.example` to `.env` and configure secrets. Never commit `.env`.
2. Start PostgreSQL: `docker compose up -d postgres`.
3. Export the variables from `.env` in your shell/IDE run configuration.
4. Build: `mvn clean verify`.
5. Run: `mvn spring-boot:run`.
6. Health: `http://localhost:8080/actuator/health` (public).
7. Import `postman/Enterprise-AI-Assistant.postman_collection.json` into Postman.

Default local-only Basic Auth is `developer` / `change-me`. Override `APP_USERNAME` and `APP_PASSWORD` before use. The default is not suitable for any shared or production environment.

### OpenAI provider

Set `AI_CHAT_PROVIDER=openai`, `AI_EMBEDDING_PROVIDER=openai` and provide `OPENAI_API_KEY`. The default embedding dimension is 1536 for `text-embedding-3-small`.

### Ollama provider

Install and start Ollama, pull a chat model and `nomic-embed-text`, then set both provider variables to `ollama`. Set `EMBEDDING_DIMENSIONS` to the actual output dimension of your selected embedding model and ensure the pgvector schema is initialized consistently. If switching embedding dimensions after data has been stored, recreate the vector-store table only after backing up any data you need.

## API quick start

```bash
curl -u developer:change-me http://localhost:8080/api/v1/health

curl -u developer:change-me -H 'Content-Type: application/json' \
  -d '{"message":"Explain Spring AI","useKnowledgeBase":false,"enableTools":false}' \
  http://localhost:8080/api/v1/chat

curl -u developer:change-me -H 'Content-Type: application/json' \
  -d '{"source":"engineering-handbook","text":"Spring AI supports chat models, embeddings, vector stores and tools."}' \
  http://localhost:8080/api/v1/knowledge/text

curl -u developer:change-me -H 'Content-Type: application/json' \
  -d '{"question":"What does Spring AI support?"}' \
  http://localhost:8080/api/v1/rag/ask
```

## PDF ingestion

```bash
curl -u developer:change-me -F 'file=@./sample.pdf' http://localhost:8080/api/v1/knowledge/pdf
```

Only text-based PDFs are supported by this V1 extraction flow. Scanned PDFs require OCR, which is a planned extension.

## Important implementation boundaries

- Conversation history is persisted in PostgreSQL and sent as bounded transcript context. This is a simple application-managed memory strategy, not a replacement for Spring AI's advanced Session Memory API.
- The RAG flow is implemented with Spring AI `VectorStore`; ingestion is synchronous in this learning edition.
- The demo tools use fixed sample data and have no external side effects.
- Basic Auth is intentionally simple for local learning. Production should use OIDC/JWT and role/tenant authorization.
- Prompt safety checks are illustrative and cannot guarantee prompt-injection prevention.
- Model calls require valid provider credentials and network/model availability. Without them the application can start but AI endpoints will fail at model invocation.

## Project layout

```text
src/main/java/com/amit/aiassistant/
  config/       AI and security configuration
  controller/   REST endpoints
  dto/          request/response records
  ai/tools/     Java functions exposed to the model
  repository/   JDBC conversation persistence
  service/      chat, RAG, documents, chunking and input safety
  exception/    centralized ProblemDetail responses
src/main/resources/schema.sql
src/test/java/  unit tests
postman/        API collection
docs/           architecture and curriculum
```

## Testing

Run `mvn test` or `mvn clean verify`. The included tests cover chunking, input validation and the health endpoint. Add PostgreSQL/Testcontainers integration tests and model-evaluation tests before production deployment.

## Curriculum

See [`docs/CURRICULUM.md`](docs/CURRICULUM.md) for the Java 21/24/25/27 comparison track and step-by-step Spring AI learning sequence. See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for runtime and security design.
