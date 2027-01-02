# Release and rollback procedure

## Before release
- Confirm reviewed commit SHA and successful CI.
- Run unit, integration, security and tenant-isolation tests.
- Validate migrations and rollback strategy on a production-like copy.
- Verify secret injection, provider availability and spend caps.
- Check dashboards, alerts, backup freshness and restore procedure.
- Deploy to staging and run smoke and retrieval checks.

## Progressive rollout
1. Deploy one canary replica with readiness/liveness probes.
2. Verify error rate, p95 latency, provider failures and retrieval quality.
3. Increase traffic in controlled increments.
4. Stop immediately on tenant isolation, authentication or data integrity regression.

## Rollback
- Roll back to the last known-good immutable image digest.
- Do not automatically reverse destructive database migrations.
- Keep schema changes backward compatible through the rollback window.
- Verify health, auth, tenant boundaries and representative retrieval.
- Record decision and resulting SHA.