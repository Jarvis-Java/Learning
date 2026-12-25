# ADR 0006: Observability boundaries

- Status: Accepted
- Decision: Micrometer for bounded metrics and W3C trace context for distributed traces; route OTLP through a collector.
- Context: prompts and retrieved documents may contain sensitive business data; high-cardinality labels also create cost and reliability problems.
- Consequences: telemetry records operational metadata only. Prompt/completion content must never be metric labels or default span attributes. Sampling and retention are environment-specific.
- Alternatives: direct vendor SDK instrumentation was rejected as the default to avoid coupling application code to one backend.