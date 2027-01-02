# AWS deployment blueprint

Target: EKS or ECS Fargate for container services; RDS PostgreSQL with PostGIS extension; MSK or Amazon MQ for messaging; ElastiCache Redis; S3 for media; Cognito or external OIDC; Secrets Manager; CloudWatch/X-Ray; ALB + AWS WAF; ECR; KMS.

Production checklist:
- VPC private subnets for services and data; public ingress only at ALB/WAF.
- Separate IAM roles per workload using IRSA/task roles; no static access keys.
- RDS Multi-AZ, encryption, PITR, connection pooling and tested restore.
- MSK replication, ACLs, TLS and DLQ retention.
- HPA/autoscaling based on CPU, memory and queue lag.
- Blue/green or canary deployment with health gates.
- Terraform remote state, policy checks, drift detection and cost budgets.

This is a design blueprint; no AWS resources are provisioned.
