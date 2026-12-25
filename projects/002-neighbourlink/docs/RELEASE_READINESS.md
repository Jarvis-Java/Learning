# NeighbourLink release-readiness review

**Review state: NOT READY FOR RELEASE.** The current review build has a more complete local application vertical slice, but full compilation, runtime integration, security and resilience verification have not been performed.

## Current repository shape

- 10 Spring Boot service modules plus one shared-security Maven module and the root aggregator.
- 12 Maven POM files.
- React + TypeScript frontend with OIDC PKCE, discovery, catalogue, cart and sandbox checkout source.
- PostgreSQL/PostGIS database-per-service bootstrap and local Docker Compose definitions.

## Positive changes in this review

1. Shared service-boundary JWT validation is configured for signature, issuer and API audience; Keycloak realm roles map to Spring roles.
2. Gateway uses a deny-by-default policy and role-specific API route rules.
3. Internal service ports are no longer published on the host.
4. Checkout derives customer and tenant identity from the signed JWT, resolves the merchant through Discovery, and uses Catalog prices rather than client-supplied prices.
5. Merchant profile and store operations check JWT owner identity; merchant approval is admin-only.
6. Inventory has row-locked reservations, stock ledger adjustments and a scheduled expiry worker.
7. Frontend uses PKCE, live gateway APIs, catalogue browsing, a cart and sandbox checkout.
8. Checkout attempts compensating operations and looks up payment/fulfillment results after ambiguous timeouts.

## Remaining blockers

1. **Build verification:** Maven, frontend build/test and Docker build/startup have not been executed in this environment.
2. **Saga durability:** checkout is synchronous; persisted saga steps are not yet driven by a recovery worker. Process crashes can leave partial side effects requiring manual reconciliation.
3. **Eventing:** order outbox records are written, but no Kafka relay/consumer/inbox/DLQ pipeline exists.
4. **Inventory lifecycle:** reservations expire, but confirmation/consumption and full order settlement are not complete. The order-to-stock state machine needs database-backed tests.
5. **Authorization:** gateway and service authentication are configured, but full object-level tenant authorization across catalog, stock, payment, delivery and notifications is not complete. Merchant ownership is not enforced for every related store/catalog operation.
6. **Merchant/catalog:** product update/delete, variants, pricing, pagination/search, media, hours, merchant verification and complete portal remain incomplete.
7. **Payments:** sandbox only; no signed provider webhook, capture/void, settlement or reconciliation.
8. **Fulfillment:** no full partner offer/acceptance workflow, proof-of-delivery flow, latest location query or live tracking UI.
9. **Notifications:** no email/SMS provider adapters, delivery worker, retry policy or delivery receipts.
10. **Frontend:** no full merchant, operator, delivery, support or finance portals; customer order history is incomplete.
11. **Cloud/operations:** GCP/AWS infrastructure remains starter blueprint; no deployment, backup/restore, DR, SLO or cost validation.
12. **Testing:** controller/repository tests, security negative tests, concurrent database tests, contract tests, end-to-end checkout tests, browser tests and load/resilience tests remain release gates.

## Executed checks

- Static repository verifier passed.
- 12 Maven POM XML files parsed.
- 12 YAML files parsed (Compose, CI and 10 service configs).
- 5 JSON files parsed.
- PostgreSQL init shell script passed `bash -n`.
- Pure Java order/fulfillment lifecycle classes compiled and 4 smoke assertions passed.
- Standalone TypeScript store search module passed strict `tsc` checking.

## Blocked checks

Maven and Docker are not installed in the execution environment. Frontend dependencies are not present. Attempts to reach Maven Central and npm registry failed due DNS resolution. Therefore Maven/JUnit, complete frontend build/Vitest, Compose/container, DB migration, OIDC browser and end-to-end tests have not run.

## Release acceptance gates

- Clean `mvn -B verify` on Java 17.
- Clean frontend install, strict typecheck, production build and Vitest suite.
- Docker Compose config, all image builds, startup and health smoke checks.
- Clean Postgres/PostGIS migration tests.
- Keycloak import, login/logout PKCE and gateway/service JWT/audience/role tests.
- Controller/repository tests and object-level authorization negative tests for each service.
- End-to-end checkout tests for success, duplicate key, stale/invalid SKU, insufficient stock, payment failure, timeout, compensation and process recovery.
- Concurrency test proving no inventory oversell and no double charge.
- Kafka outbox/consumer/DLQ contract and recovery tests.
- Dependency, secret, container, SAST and IaC scans with no unresolved critical/high findings.
- Deployment/rollback, backup/restore, DR and observability validation.

## Publication

No GitHub changes have been published. A review pull request may be created only after the release candidate has passed the agreed verification gates and the user explicitly approves publication.
