# Learning curriculum: Java + Spring AI

The application is delivered as one integrated codebase. Learn it in the following order without splitting the implementation into disconnected mini-projects.

1. Java 21 baseline: records, sealed types, pattern matching, virtual threads, concurrency and JVM diagnostics.
2. Java 24: preview language/runtime changes, class-file and performance awareness; understand preview flags before using preview features.
3. Java 25 LTS: finalized language/runtime features, structured concurrency status, scoped values, module/API evolution and migration strategy.
4. Java 27: released 15 September 2026; study its finalized and preview features, including compact object headers, structured concurrency updates and post-quantum TLS. Java 27 is a short-term feature release, not LTS, so use it for comparison and upgrade exercises rather than the default production baseline.
5. Spring Boot application structure, configuration, validation, exception handling and security.
6. Spring AI ChatClient, prompts, model options and provider portability.
7. Streaming with Reactor Flux and Server-Sent Events.
8. Structured output into Java records.
9. Tool/function calling and tool authorization.
10. Conversation persistence and memory-window design.
11. Embeddings, vector similarity, chunking and metadata.
12. RAG ingestion, retrieval, grounding and source attribution.
13. PDF extraction and document lifecycle.
14. Observability, token/cost tracking, latency and failure handling.
15. Testing: deterministic unit tests, integration tests with Testcontainers, and model evaluation.
16. Production hardening: OIDC/JWT, quotas, caching, asynchronous ingestion, deployment and CI/CD.

## Java version policy

The project targets Java 25 LTS. Java 21, 24 and 27 are comparison/learning tracks, not simultaneous compiler targets. Java 24 and Java 27 are non-LTS feature releases. Java 24 is already superseded; Java 27 is the current feature release as of this curriculum date. Java 25 remains the recommended project baseline because it is LTS. Preview features are not enabled by default.
