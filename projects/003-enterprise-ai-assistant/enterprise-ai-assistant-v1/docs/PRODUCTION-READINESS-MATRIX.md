# Production readiness matrix

| Area | Current baseline | Required before production | Evidence |
|---|---|---|---|
| Identity | Basic/JWT modes | OIDC issuer, key rotation, MFA/admin policy | auth test report |
| Tenant isolation | tenant-scoped retrieval | prove every data path/cache key is tenant-aware | isolation suite |
| Rate limiting | in-process baseline | shared gateway/Redis across replicas | concurrency test |
| Usage budget | estimated usage baseline | provider-reported tokens and durable ledger | reconciliation |
| Audit | metadata events | retention and restricted access review | audit review |
| Telemetry | Actuator/Micrometer | authenticated scrape, OTLP collector, redaction | dashboard/trace |
| Database | PostgreSQL/pgvector | HA, backups and restore test | restore evidence |
| AI provider | OpenAI/Ollama | spend caps, timeout/retry and fallback approval | chaos test |
| Deployment | Kubernetes baseline | ingress/TLS, network policy, PDB, workload identity | cluster review |
| Privacy | metadata-only audit | retention, deletion and legal hold | privacy approval |

A checked box is not evidence. Attach test output, configuration review or operational approval.