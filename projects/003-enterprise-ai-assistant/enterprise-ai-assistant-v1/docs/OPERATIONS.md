# Operations and production hardening

## Runtime profiles

- The default profile is intended for local development and Docker Compose.
- Activate `prod` with `SPRING_PROFILES_ACTIVE=prod` in a deployed environment.
- The production profile deliberately requires database and application credentials to be supplied through environment variables.
- Never commit `.env`, provider API keys, database credentials, or production passwords.

## Required production configuration

| Variable | Purpose |
|---|---|
| `DB_URL` | PostgreSQL JDBC URL |
| `DB_USERNAME`, `DB_PASSWORD` | Database credentials |
| `APP_USERNAME`, `APP_PASSWORD` | HTTP Basic application credentials for this learning deployment |
| `OPENAI_API_KEY` | OpenAI provider key when OpenAI is selected |
| `AI_CHAT_PROVIDER` | `openai` or `ollama` |
| `AI_EMBEDDING_PROVIDER` | `openai` or `ollama` |

For production, replace the single-user HTTP Basic configuration with OIDC/OAuth2 resource-server JWT validation, role/tenant authorization, secret-manager integration and key rotation. Do not expose the application directly to the public internet without a TLS-terminating gateway.

## Observability

Every HTTP response includes `X-Correlation-ID`. A safe client-provided value is propagated; malformed or oversized values are replaced with a generated UUID. Include the MDC field `correlationId` in your logging layout when configuring centralized logging.

Expose only the required Actuator endpoints. Restrict Prometheus scraping to the monitoring network. Never expose environment, configuration-properties, heap-dump or thread-dump endpoints publicly.

## AI safety and data governance

- Treat retrieved documents and tool output as untrusted input.
- Apply authorization before retrieval; the current vector-store example is a shared learning knowledge base and is not a tenant-isolated document store.
- Add malware scanning, content-type verification, OCR limits and document retention policies before accepting arbitrary uploads.
- Keep model tool functions read-only unless the caller is independently authorized for the requested business operation.
- Avoid logging raw prompts, uploaded document contents, credentials or personal data.
- Establish provider retention, residency and contractual controls before sending confidential data to an external model.
- The sample phrase filter is only a demonstration. It is not a prompt-injection security boundary.

## Reliability checklist

- Set connection-pool limits and database backup/restore procedures.
- Configure request, model-call and upload timeouts at the gateway and application layers.
- Add distributed rate limiting and per-user token budgets before multi-user rollout.
- Use retry with backoff only for transient provider failures; avoid blind retries for non-idempotent tools.
- Add PostgreSQL migrations and integration tests before schema changes.
- Validate provider quotas, model availability and embedding dimensions in deployment checks.
