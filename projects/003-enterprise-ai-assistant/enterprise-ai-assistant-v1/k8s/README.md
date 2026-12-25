# Kubernetes deployment

1. Build and publish the application image to the registry configured by your organization.
2. Create namespace and secrets. Never commit secret values:
   `kubectl create secret generic enterprise-ai-secrets -n enterprise-ai --from-literal=datasource-url=... --from-literal=datasource-username=... --from-literal=datasource-password=... --from-literal=openai-api-key=...`
3. Review image name, database connectivity, resource sizing and network policies.
4. Apply: `kubectl apply -f k8s/`
5. Verify: `kubectl rollout status deployment/enterprise-ai-assistant -n enterprise-ai`

The manifests are a secure starting baseline, not a complete production platform. Add TLS ingress, network policies, workload identity, external secret management, PodDisruptionBudget, backup/restore, image signing/scanning and a distributed rate limiter before production.
