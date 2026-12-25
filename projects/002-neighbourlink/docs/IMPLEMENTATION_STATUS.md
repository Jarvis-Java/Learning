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
- Order service supports order snapshots, idempotency payload comparison, lifecycle transitions, transactional outbox writes and a scheduled Kafka relay with leased claims and retry backoff.
- Checkout validates the signed-in customer and tenant claims, resolves the store/merchant through Discovery, reads authoritative prices from Catalog, then orchestrates inventory reservation, sandbox payment authorization, fulfillment job creation and in-app notification. It attempts compensation and looks up ambiguous downstream results.
- Payment service supports sandbox authorization, idempotency payload validation and idempotent refund.
- Fulfillment service supports idempotent delivery job creation, available-job discovery, delivery-partner self-acceptance, operator dispatch, guarded lifecycle transitions and location event ingestion.
- Notification service persists idempotent in-app notifications and consumes order lifecycle events through Kafka with a PostgreSQL inbox, eventId deduplication and bounded retry/DLT handling.
- React frontend supports Keycloak Authorization Code + PKCE, live store discovery, catalogue browsing, cart and sandbox checkout.
- Local Docker Compose includes PostgreSQL/PostGIS, Kafka, Redis, Keycloak, MinIO, observability components, backend services, gateway and frontend.
- AWS/GCP starter blueprints, API/event schemas, Postman collection and engineering documentation.

## Incomplete or not production-ready

- Autonomous background saga replay, forward-step recovery, circuit breakers and verified end-to-end crash recovery. V11 adds durable checkpoints; V12 adds a durable compensation queue with leased claims, bounded exponential backoff and operator-triggered retries using the authenticated operator context. It deliberately does not replay forward checkout steps or run unauthenticated background calls.
- Kafka consumer coverage for domain events beyond order-to-notification, DLT inspection/replay tooling and alerting, plus durable saga recovery. The order outbox relay and notification consumer are implemented as review-build foundations; live runtime qualification remains outstanding.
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

Passed in the current isolated environment:
- `scripts/verify-static.py`.
- XML parsing of all 12 Maven POM files.
- YAML parsing of Compose, GitHub Actions workflow and all 10 service application configurations.
- JSON parsing of all repository JSON files.
- Bash syntax check for PostgreSQL database bootstrap.
- Java compilation of standalone order and fulfillment lifecycle classes and a 4-assertion smoke test.
- Standalone TypeScript check for the store search/filter module.

Not executed / blocked:
- Maven compilation and JUnit suite (Maven unavailable).
- Frontend dependency install, full TypeScript build and Vitest suite (dependencies absent; npm registry DNS resolution failed).
- Docker Compose validation/build/startup and container health checks (Docker unavailable).
- PostgreSQL/PostGIS migrations, Keycloak realm import, OIDC browser login, service-to-service checkout, integration tests, browser tests, load tests and cloud deployment.

Static validation is not a substitute for compilation or runtime testing. The project must not be described as fully tested or production-ready until the blocked checks pass in CI or a suitable environment.


## V10 increment notes

- Notification service consumes order lifecycle events from Kafka.
- Event envelope validation requires eventId, tenantId, aggregateId, eventType and payload customerId/status.
- The event inbox primary key provides idempotency across Kafka redelivery; inbox persistence and notification creation share a database transaction.
- Transient failures receive three bounded retries before publishing to the source topic's DLT; malformed/unsupported messages are routed without retry.
- Unit tests cover first delivery, duplicate delivery and malformed JSON. These tests have been authored but not executed in this environment.
- Production topic provisioning, DLT retention/ACLs/alerts, DLT replay operations and consumer coverage for other domain events remain outstanding.


## V11 increment notes

- Checkout persists a saga record before invoking downstream systems.
- Inventory reservations (per line), payment authorization, fulfillment creation and notification enqueue each have a durable checkpoint and idempotency key.
- Failures move the saga to compensation-required; completed compensation is recorded as COMPENSATED; incomplete compensation is moved to RECOVERY_REQUIRED.
- A scheduled scan flags stale in-flight sagas for operator review.
- Recovery queue and resolution APIs require PLATFORM_ADMIN or SUPPORT_AGENT roles.
- The operator must inspect downstream service state before resolving. Automated step replay is not included.
- Migration, Maven, end-to-end, crash/restart and authorization tests remain unexecuted in this environment.


## V12 increment notes

- Failed payment refund, fulfillment cancellation and per-SKU inventory release operations are persisted as deduplicated compensation tasks.
- Task claims are atomic and leased; abandoned IN_PROGRESS tasks become eligible after lease expiry.
- Retry policy uses exponential backoff starting at 30 seconds, capped at one hour, with eight maximum attempts.
- PLATFORM_ADMIN and SUPPORT_AGENT can inspect tasks and trigger due retries; downstream calls forward the operator's validated JWT.
- 404 responses for the target payment/job/reservation are treated as already compensated.
- When all compensation tasks complete, the saga becomes COMPENSATED and an order in COMPENSATION_REQUIRED transitions to CANCELLED.
- Retries are operator-triggered, not an autonomous background worker. A dedicated service identity and operational controls are required before enabling unattended execution.
- Flyway V4 and authored unit tests require CI/Docker execution; downstream authorization and idempotency must be validated.


## V13 increment notes

- A scheduled compensation worker polls due task rows and claims work through the V12 database lease.
- Worker obtains a Keycloak client-credentials token from a confidential service client; credentials are environment-injected and not stored in source.
- Worker is disabled by default. Missing credentials also prevent execution.
- Fulfillment cancellation accepts the dedicated COMPENSATION_WORKER role.
- Keycloak client provisioning, API audience mapping, inventory/payment role enforcement, and service-to-service object authorization require environment setup and verification before enabling.
- No autonomous forward-checkout replay is introduced; only compensation tasks are executed.
- Keycloak token issuance, downstream authorization, concurrent worker, crash/restart and full integration tests remain unexecuted.


## V15 increment notes

- Payment lookup-by-order and refund operations require COMPENSATION_WORKER, PLATFORM_ADMIN or SUPPORT_AGENT.
- Inventory reservation release uses the same role policy; ordinary reservation and payment authorization remain unchanged.
- Worker client-credentials requests use a MultiValueMap form body; token-provider failures are contained at the scheduled poll boundary.
- Added Micrometer counters for poll starts, token failures, task success/failure and task duration; no tokens or secrets are logged.
- Added focused authorization metadata and token-configuration tests. They are authored but not executed here.
- Worker remains disabled by default. Configure the Keycloak service account with COMPENSATION_WORKER only and qualify issuer/audience/role validation across downstream services before enabling.


## V16 increment notes

- Manual resolution now refuses to close a saga while compensation tasks are PENDING or IN_PROGRESS.
- Successful operator resolutions write an audit record with actor, resolution note, exhausted-task count and timestamp.
- Added an operator-only audit history endpoint and Flyway V5 migration.
- Exhausted tasks still require human downstream reconciliation; reaching the retry ceiling is not proof of compensation.
- Runtime migration, Maven/JUnit, authorization, concurrency and end-to-end checks remain unexecuted.


## V17 increment notes

- Outbox claims now receive a unique fencing token. Success/failure updates require the same token, preventing stale workers from overwriting a newer claim after lease expiry.
- Delivery retries are bounded by max_attempts (default 12); exhausted events receive dead_lettered_at and are excluded from normal polling.
- Added claimed, published, retry-scheduled and dead-lettered Micrometer counters.
- Flyway V6 adds claim_token, max_attempts and dead_lettered_at with a check constraint and dead-letter index.
- Kafka delivery remains at-least-once; consumers must deduplicate by eventId. Dead-letter replay is an operator-controlled procedure, not automatic.
- Runtime Maven/JUnit, PostgreSQL/Flyway, Kafka broker, concurrent relay and crash/restart checks remain unexecuted.


## V18 increment notes

- Dead-letter listing is limited to 1–100 rows and returns operational metadata, not the event payload.
- Replay requires a nonblank operator reason and takes the actor from the authenticated principal.
- Replay is transactional with a conditional update and audit insert; the original event ID and payload remain unchanged.
- Replaying is not proof that a prior Kafka send did not succeed. Confirm downstream state and deduplication before use.
- Verify method security is enabled and PLATFORM_ADMIN maps to ROLE_PLATFORM_ADMIN before exposing these routes.
- Runtime migration, Maven/JUnit, authorization, concurrency and Kafka checks remain unexecuted.
