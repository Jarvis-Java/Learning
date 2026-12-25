# NeighbourLink V13 — autonomous compensation worker

## What changed

- Added a scheduled compensation worker in order-service.
- Worker polls due tasks in bounded batches, obtains a Keycloak client-credentials token, claims each task with the existing database lease and invokes payment refund, fulfillment cancellation or inventory release.
- Failures retain the V12 exponential backoff and attempt ceiling.
- Worker is disabled by default. If credentials are absent, it does not run.
- Added a dedicated `COMPENSATION_WORKER` role check for fulfillment cancellation. Do not grant PLATFORM_ADMIN or SUPPORT_AGENT to the service account.

## Keycloak provisioning required before enabling

1. Create a confidential OpenID Connect client named `neighbourlink-compensation-worker`.
2. Enable Service Accounts and Client Authentication; disable browser flows and direct access grants.
3. Generate a strong client secret and store it in the deployment secret manager as `SAGA_WORKER_CLIENT_SECRET`.
4. Assign only the realm role `COMPENSATION_WORKER` to the service account.
5. Configure the client to receive the `neighbourlink-api` audience in its access token (same API audience expected by resource servers).
6. Set `SAGA_WORKER_CLIENT_ID`, `SAGA_WORKER_CLIENT_SECRET` and `OIDC_TOKEN_URI`. Set `APP_SAGA_WORKER_ENABLED=true` only after all downstream service authorization tests pass.

## Required downstream authorization qualification

The fulfillment cancellation endpoint explicitly accepts COMPENSATION_WORKER. Verify inventory and payment service security filters accept only authenticated service tokens for their compensation operations, and tighten their authorization rules to the dedicated role before production. The current payment/inventory endpoints have broader existing authorization behavior and need a separate service-specific authorization hardening pass.

## Safety / operations

- Worker is off by default and bounded by batch size.
- Leases recover abandoned claims; task retry limits and backoff remain in force.
- Monitor EXHAUSTED tasks, worker poll failures, token failures, and compensation queue age.
- Do not enable in production until Keycloak audience/role mapping, downstream object authorization, idempotency and duplicate-worker concurrency have been tested.
- The current token client uses client credentials and never embeds secrets in source control.

## Verification status

Tests and runtime checks must run in CI/Docker. Keycloak service-account issuance, audience validation, role enforcement, DB lease concurrency, crash recovery and downstream compensation tests have not been executed here. This is an engineering review increment, not production certification.
