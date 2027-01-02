# Grafana dashboard

Create a Prometheus data source and use the starter dashboard JSON in this directory. Confirm metric names against the deployed Micrometer version.

Recommended panels: request rate/status/latency; JVM heap/GC/thread count; database active/idle/pending connections; provider latency/errors/estimated token usage; retrieval latency/empty-result ratio/evaluation scores.

Never use user, tenant, document, conversation or prompt labels. Tenant usage belongs in a separately authorized aggregate API.