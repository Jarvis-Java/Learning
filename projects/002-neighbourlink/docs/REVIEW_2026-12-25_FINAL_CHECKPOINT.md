# NeighbourLink — Review checkpoint (2026-12-25)

## Result

**Not release-ready.** This checkpoint records the checks that can be executed in the current isolated environment. It is not a production-readiness or end-to-end test certificate.

## Checks executed

| Check | Result |
|---|---|
| `python3 scripts/verify-static.py` | PASS |
| `bash scripts/verify-domain-smoke.sh` | PASS — 5 assertions |
| TypeScript isolated typecheck of `storeSearch.ts` | PASS |
| Store-search behavior smoke test | PASS — 5 assertions |
| Maven reactor build / JUnit | BLOCKED — Maven is not installed |
| Frontend full Vite build / Vitest | BLOCKED — npm dependencies are not installed; offline package cache is incomplete |
| Docker Compose config / image builds / startup | BLOCKED — Docker is not installed |
| PostgreSQL migration execution | NOT RUN — no PostgreSQL runtime |
| Keycloak realm import and browser OIDC login | NOT RUN — no Docker runtime |
| Cross-service checkout / compensation | NOT RUN — no running service stack |
| Security, load, concurrency and resilience tests | NOT RUN |

## Scope represented by this review build

The source contains ten Spring Boot service modules, a shared security module, a React/Vite frontend, PostgreSQL migrations, a Keycloak development realm, Docker Compose configuration, API contracts, and infrastructure blueprints.

Implemented vertical-slice foundations include OIDC/JWT validation configuration, merchant/store APIs, discovery queries, catalogue APIs, inventory reservation/adjustment logic, order persistence/lifecycle, synchronous sandbox checkout orchestration, sandbox payment intents/refunds, delivery-job lifecycle/location ingestion, and persistent in-app notification queue APIs.

## Release blockers / incomplete capabilities

1. The checkout coordinator is synchronous and does not have a durable, independently executing saga orchestrator with restart recovery and operator reconciliation.
2. Kafka is present in local infrastructure but the end-to-end outbox publisher, consumers, retry policy and dead-letter workflows are not fully implemented/verified.
3. Payment is a sandbox simulation. There is no live PSP adapter, signed provider webhook lifecycle or settlement reconciliation.
4. Notification persistence exists, but production email/SMS provider adapters and delivery workers/retries are incomplete.
5. Merchant and delivery-partner workflows are partial; full role-specific operational portals and delivery tracking UX are incomplete.
6. Frontend is a customer-facing review slice, not a complete multi-role application. Store search currently uses demo coordinates.
7. GCP/AWS directories are deployment starting points, not validated production infrastructure modules.
8. Full automated tests, security testing, load testing and end-to-end tests have not run.

## Reproducible local checks

Run:

```bash
bash scripts/verify-local.sh
```

For release validation in an environment with the dependencies installed:

```bash
mvn -B verify
cd frontend && npm install && npm run build && npm test
cd .. && docker compose config --quiet
docker compose up --build
```

Then execute the documented Postman collection and verify Keycloak login, store discovery, catalogue, checkout, order state, inventory reservation/release, payment compensation, fulfillment and notification behavior.

## Publication status

No GitHub commit, push, branch or pull request has been created. Publication remains gated on a separate successful verification run and explicit user approval.
