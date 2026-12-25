# Terraform deployment starter

This folder is reserved for environment-specific GCP modules. Before applying:
1. Choose project, region, VPC, Cloud SQL version/tier and Cloud Run sizing.
2. Add remote state with locking and encryption.
3. Provision Secret Manager, Cloud SQL, Artifact Registry, Cloud Run, service accounts with least privilege, Cloud Logging/Monitoring and HTTPS edge.
4. Confirm PostGIS extension availability for selected Cloud SQL engine/version.
5. Add policy checks, plan review and separate state per environment.

No resources are provisioned by this scaffold. Never apply to a production project without reviewed variables, IAM and cost estimates.
