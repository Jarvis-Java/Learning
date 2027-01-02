# Observability and SLOs

Starter objectives: 99.5% monthly availability, API p95 below 1.5 seconds, retrieval p95 below 750 ms. Establish a measured baseline before paging on these values.

Instrument HTTP status/duration, provider latency/errors/retries, retrieval latency/empty results, token estimates, budget rejections, safety blocks, JVM and database pool health.

Keep metric labels bounded: provider, operation, outcome and model family only. Never label metrics with tenant IDs, user IDs, prompts, conversation IDs, document IDs or email addresses.

Trace request -> orchestration -> retrieval -> vector store -> model provider using W3C trace context. Configure OTLP through a collector with TLS/authentication. Do not attach prompts, answers, authorization headers or raw PII to spans.

See observability/prometheus/alerts.yml and docs/INCIDENT-RUNBOOK.md. Every alert needs an owner, runbook and actionable symptom.