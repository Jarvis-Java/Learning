# API notes

Base path: `/api/v1`

- `GET /health` returns application health.
- `GET /lessons` returns lesson summaries.
- `GET /lessons/{slug}` returns lesson metadata and its JSONB scene definition.

The first seeded lesson slug is `api-gateway-request-flow`. Scene definitions contain a version, nodes and ordered events. Each event identifies source and destination node IDs, a label, duration and explanatory text.
