# Multi-cloud deployment approach

## GCP
GKE Autopilot or Cloud Run for services; Cloud SQL PostgreSQL/PostGIS; Pub/Sub or managed Kafka; Memorystore; Cloud Storage; Secret Manager; Workload Identity; Cloud Logging/Monitoring/Trace; HTTPS Load Balancer + Cloud Armor; Artifact Registry.

## AWS
EKS or ECS Fargate; RDS PostgreSQL/PostGIS; MSK or Amazon MQ; ElastiCache; S3; Secrets Manager; IAM roles/IRSA; CloudWatch/X-Ray; ALB + AWS WAF; ECR.

## Shared delivery controls
- Terraform per cloud, environment and state.
- Immutable container tags by commit SHA; SBOM and image scanning.
- Progressive delivery, health gates, rollback and migration compatibility.
- Private networking, least-privilege identities, no static cloud credentials.
- Per-service autoscaling and connection pool budgets.
- Cloud-specific SLO dashboards, alerts, budget controls and DR drills.

No resources have been deployed. The included Terraform folders are provider configuration starters, not complete infrastructure modules. Cloud readiness requires environment-specific network, IAM, database, messaging, DNS, certificate and policy modules.
