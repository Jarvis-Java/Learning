# ADR 0007: Progressive delivery

- Status: Accepted
- Decision: canary deployment and explicit SLO gates before broad rollout.
- Context: model providers, vector search and databases are independent failure domains; a successful container start does not prove service health.
- Consequences: release automation observes readiness, API errors, latency, provider health and retrieval quality. Rollback preserves backward-compatible schema.
- Alternatives: all-at-once deployment was rejected due to its larger blast radius.