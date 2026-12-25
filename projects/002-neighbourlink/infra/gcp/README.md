# GCP deployment blueprint

Target: GKE Autopilot or Cloud Run for stateless services; Cloud SQL for PostgreSQL/PostGIS; Pub/Sub; Memorystore Redis; Cloud Storage; Identity Platform or external OIDC; Secret Manager; Cloud Logging/Monitoring/Trace; HTTPS Load Balancer + Cloud Armor; Artifact Registry.

Production checklist:
- Private VPC, private service access, restricted egress and Cloud NAT.
- Per-service service accounts with least privilege.
- Cloud SQL HA, PITR, connection pooling and restore drills.
- Pub/Sub retry policy, dead-letter topics and message retention.
- Workload Identity; no service account key files.
- Progressive rollout, probes, min/max instances and concurrency tuning.
- Terraform remote state, plan review, policy checks and budget alerts.

This is a design blueprint; no GCP resources are provisioned.
