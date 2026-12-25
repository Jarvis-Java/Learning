# Release checklist

## Before merging
- [ ] CI passes on JDK 25.
- [ ] Unit and integration tests pass.
- [ ] OpenAPI/Postman examples match the running API.
- [ ] No secrets or local environment files are committed.
- [ ] Dependency and container image scans are clean.
- [ ] Database migration and rollback strategy is reviewed.

## Before production
- [ ] OIDC/JWT replaces demo HTTP Basic authentication.
- [ ] Tenant-aware document metadata and retrieval filters are implemented.
- [ ] Distributed rate limiting and per-user token budgets are enabled.
- [ ] TLS, gateway timeouts, upload limits and WAF policies are configured.
- [ ] Backups, restore drills, retention and deletion policies are tested.
- [ ] Provider privacy, retention and data-residency requirements are approved.
- [ ] Alerting covers model errors, latency, token usage, vector-store failures and database saturation.
- [ ] Load, security and prompt-injection evaluations are completed.
