# NeighbourLink implementation status

**Current state: engineering review build; not release-certified.** This document distinguishes source implementation from executed verification.

## Source implemented
- Ten independently packaged Spring Boot services and a Maven aggregator.
- Shared stateless Spring Security module for eight service boundaries, with JWT signature, issuer and audience validation plus Keycloak realm-role/scope mapping.
- Identity service JWT validation and authenticated profile endpoint.
- Reactive API Gateway JWT validation, deny-by-default route policy, role-specific API route rules and explicit local CORS policy.
- Keycloak realm import with local demo roles/users, PKCE S256 public client, API audience mapper and tenant claim mapper.
- Internal backend service ports are not published to the host in Compose.
- Merchant onboarding derives owner identity from the validated JWT; merchant profile/store access is owner-scoped; admin approval/rejection endpoint exists.
- Discovery service supports PostGIS radius search and store detail lookup.
- Catalog service supports active product create/list/update/deactivate with pagination/category filtering and merchant-store ownership verification.
- Inventory supports pessimistically locked stock reservations, idempotent reservation retries, stock adjustments with ledger entries, and scheduled expiry of unconfirmed reservations.
- Order service supports order snapshots, idempotency payload comparison, lifecycle transitions, transactional outbox writes and a scheduled Kafka relay with fenced claims and bounded retries/dead-letter state.
- Order outbox includes a PLATFORM_ADMIN-only dead-letter inspection/replay API with transactional operator audit history; replay retains the original event ID and remains at-least-once.
- Checkout validates the signed-in customer and tenant claims, resolves the store/merchant through Discovery, reads authoritative prices from Catalog, then orchestrates inventory reservation, sandbox payment authorization, fulfillment job creation and in-app notification. It attempts compensation and looks up ambiguous downstream results.
- Payment service supports sandbox authorization, idempotency payload validation and idempotent refund.
- Fulfillment service supports idempotent delivery job creation, available-job discovery, delivery-partner self-acceptance, operator dispatch, guarded lifecycle transitions and location event ingestion.
- Notification service persists idempotent in-app notifications and consumes order lifecycle events through Kafka with a PostgreSQL inbox, eventId deduplication and bounded retry/DLT handling.
- React frontend supports Keycloak Authorization Code + PKCE, live store discovery, catalogue browsing, cart and sandbox checkout.
- Local Docker Compose includes PostgreSQL/PostGIS, Kafka, Redis, Keycloak, MinIO, observability components, backend services, gateway and frontend.
- AWS/GCP starter blueprints, API/event schemas, Postman collection and engineering documentation.

## Incomplete or not production-ready
- Autonomous background saga replay, forward-step recovery, circuit breakers and verified end-to-end crash recovery. V11 adds durable checkpoints; V12 adds a durable compensation queue with leased claims, bounded exponential backoff and operator-triggered retries using the authenticated operator context. It deliberately does not replay forward checkout steps or run unauthenticated background calls.
- Kafka consumer coverage for domain events beyond order-to-notification, DLT inspection/replay tooling and alerting, plus durable saga recovery. The order outbox now has a controlled operator replay path; notification consumer DLT operations and alerting remain outstanding.
- Merchant/store operator workflow UI, ownership scoping across all catalog/inventory actions, opening hours, verification documents and audit history.
- Catalog update/delete, variants, price lists, pagination, search and media management.
- Inventory reservation confirmation/consumption and complete order-to-stock settlement lifecycle.
- Real payment provider integration, signed webhook verification, capture/void, settlement and reconciliation. Payment is sandbox-only.
- Delivery partner offer/acceptance, proof of delivery, latest-location API and live tracking UI.
- Notification workers, email/SMS adapters, templates, preferences, retries and delivery receipts. Notifications are in-app queue only.
- Complete customer order history, merchant/operator, support and finance frontends.
- Production-grade GCP/AWS Terraform modules, private networking, secrets, managed services, backups/DR and deployment validation.
- Complete API object-level authorization for every service resource, MFA policy, rate limiting, request-size controls and security qualification.

## Verification status
Previously recorded static checks passed in an isolated environment; they do not verify this V18 increment.

Not executed for V18:
- Maven compilation and JUnit suite.
- PostgreSQL V7 migration and transactional replay behavior.
- Spring method-security activation and PLATFORM_ADMIN authorization integration.
- Concurrent replay, stale-lease, Kafka duplicate delivery and consumer idempotency tests.
- Docker Compose, browser, load and cloud deployment tests.

Static validation is not a substitute for compilation or runtime testing. The project must not be described as fully tested or production-ready until the blocked checks pass in CI or a suitable environment.

## V18 increment notes
- Dead-letter listing is limited to 1–100 rows and returns operational metadata, not the event payload.
- Replay requires a nonblank operator reason and takes the actor from the authenticated principal.
- Replay is transactional with a conditional update and audit insert; the original event ID and payload remain unchanged.
- Replaying is not proof that a prior Kafka send did not succeed. Confirm downstream state and deduplication before use.
- Verify method security is enabled and PLATFORM_ADMIN maps to ROLE_PLATFORM_ADMIN before exposing these routes.
- Runtime migration, Maven/JUnit, authorization, concurrency and Kafka checks remain unexecuted.
