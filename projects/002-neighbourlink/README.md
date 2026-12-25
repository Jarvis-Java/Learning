# NeighbourLink — Microservices Edition

Project 002 | Java 17 | Spring Boot 3.4 | Spring Cloud Gateway | React + TypeScript | PostgreSQL/PostGIS | Keycloak

NeighbourLink is a hyperlocal commerce application for discovering neighbourhood stores, browsing catalogues, reserving inventory, placing sandbox orders and coordinating fulfilment.

## Services

- `identity-service`: validates Keycloak-issued JWTs and exposes the authenticated profile.
- `shared-security`: common stateless JWT validation, issuer/audience checks and Keycloak realm-role mapping for service APIs.
- `api-gateway`: edge routing, OIDC JWT validation, role-based route policy and browser CORS.
- `merchant-service`: merchant onboarding, owner-scoped profile/store access and admin approval.
- `discovery-service`: PostGIS radius search.
- `catalog-service`: product create/list/update/deactivate with merchant ownership checks.
- `inventory-service`: locked stock reservations, idempotent adjustments and scheduled reservation expiry.
- `order-service`: order snapshots, idempotency, lifecycle, Kafka outbox relay, synchronous checkout, durable saga checkpoints, bounded compensation retries and a disabled-by-default client-credentials recovery worker.
- `payment-service`: idempotent sandbox payment authorization/refund simulation.
- `fulfillment-service`: delivery job creation, partner acceptance, assignment, lifecycle and location event ingestion.
- `notification-service`: persistent idempotent in-app notification queue with Kafka order-event consumption, database inbox deduplication and dead-letter publishing.
- `frontend`: React storefront with OIDC Authorization Code + PKCE, live store/catalogue API calls, cart and sandbox checkout.

## Local development

Requirements: Docker Engine with Compose v2. The frontend container and gateway are published on localhost; backend service ports remain private on the Compose network.

1. Copy `.env.example` to `.env` and replace the local-only passwords.
2. Run `docker compose up --build`.
3. Open the application at `http://localhost:5173`.
4. Keycloak admin console: `http://localhost:8180` (local bootstrap admin configured by `.env`).
5. Gateway health: `http://localhost:8080/actuator/health`.
6. Grafana: `http://localhost:3000`; Jaeger: `http://localhost:16686`.

### Local demo accounts

All demo accounts use the local-only password `NeighbourLink-Local-Only-123!`:

- `demo.customer` — CUSTOMER
- `demo.merchant` — MERCHANT_OWNER and STORE_OPERATOR
- `demo.merchant2` — MERCHANT_OWNER and STORE_OPERATOR
- `demo.delivery` — DELIVERY_PARTNER
- `demo.admin` — PLATFORM_ADMIN

These credentials and the Keycloak admin fallback are for local development only. Change/remove them and replace all local secrets before any shared environment. Do not deploy this Compose configuration to production.

The local realm config pins the public issuer to `http://localhost:8180`; backend containers use the internal Keycloak JWK endpoint while validating that public issuer. The browser client uses PKCE S256 and the API gateway validates signature, issuer and `neighbourlink-api` audience.

The demo customer has a local tenant claim and can discover stores, browse the seeded Aundh/Baner catalogue, add products to a cart and submit a sandbox checkout. Delivery coordinates shown in the UI are demo coordinates and must be changed for a test address.

## Build and test

- Backend: `mvn -B verify` (Maven 3.9+ and Java 17+).
- Frontend: `cd frontend && npm install && npm run build && npm test` (Node 22+).
- Local dependency-free checks: `bash scripts/verify-local.sh` (static checks, Java domain smoke tests and frontend store-search smoke tests).
- Compose validation: `docker compose config --quiet`.

CI runs the static verifier, Maven verify, frontend production build and frontend tests. Container build/Compose smoke verification is a separate release gate.

## Important delivery status

This is an **engineering review build**, not a production-certified commerce platform. The current vertical slice includes authentication, discovery, catalogue browsing, cart and sandbox checkout foundations. Payment is simulated; email/SMS adapters, consumer operations for all domain events and autonomous background saga replay, full merchant/operator portals, live delivery tracking UI, production payment integration, cloud IaC modules, observability dashboards/alerts, and comprehensive end-to-end/resilience/security tests still require completion.

Maven, Docker and npm dependencies were unavailable in the current isolated execution environment, and outbound DNS resolution failed. Therefore full Java compilation/JUnit, frontend dependency-based build/tests, Compose startup, database migrations, service integration and browser checkout have not been executed here. Do not infer release readiness from static validation alone.

See `docs/IMPLEMENTATION_STATUS.md`, `docs/RELEASE_READINESS.md`, `docs/REVIEW_2026-12-25.md` and `docs/REVIEW_2026-12-25_FINAL_CHECKPOINT.md` for the implementation and verification record. V8/V9 source is available on the review branch; V10 Kafka consumer changes are proposed in a separate draft pull request.


V12 adds a compensation task queue with leased claims, bounded exponential backoff and operator-triggered retries. See `docs/V12_COMPENSATION_RETRY_QUEUE.md`.
