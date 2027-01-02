# Architecture

## Runtime components

- Spring MVC REST API: chat, streaming, structured plans, conversations and knowledge ingestion.
- Spring AI ChatClient: provider-neutral model interaction. `AI_CHAT_PROVIDER` selects OpenAI or Ollama through Spring AI model selection.
- PostgreSQL: durable conversation and message history.
- pgvector: vector storage for document chunks and semantic retrieval.
- Apache PDFBox: extracts text from PDF uploads before chunking and embedding.
- Spring Security: HTTP Basic authentication for this learning reference implementation.
- Actuator + Micrometer: health, metrics and Prometheus endpoint.

## Request flow

1. Request enters the authenticated REST controller.
2. Bean Validation and `PromptSafetyService` validate input.
3. `ChatService` loads the recent conversation transcript owned by the authenticated principal.
4. Optional retrieval fetches top-k semantically similar document chunks.
5. Spring AI calls the selected chat model; optional Java tools are exposed only when the request opts in.
6. User and assistant messages are persisted in PostgreSQL.

## RAG ingestion flow

PDF/text -> extraction -> normalization -> overlapping chunks -> Spring AI embeddings -> pgvector.
Question -> embedding similarity search -> retrieved source chunks -> grounded prompt -> answer + source list.

## Security notes

This is an educational reference implementation, not a security-certified production system. Basic authentication uses one configured in-memory user. Use TLS, a managed identity provider/OIDC, per-user authorization, secrets management, upload malware scanning, request quotas, audit trails and a dedicated prompt-injection threat model before production. The simple prompt safety filter is not a substitute for model-side and application-side security controls.
