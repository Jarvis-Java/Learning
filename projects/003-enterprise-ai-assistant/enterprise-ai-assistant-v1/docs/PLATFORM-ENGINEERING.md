# Platform engineering, agents and evaluation

## Multi-agent workflow
`POST /api/v1/agents/run` executes Planner → Researcher → Executor → Reviewer.
The researcher uses the tenant-filtered hybrid retrieval service. Each model stage is bounded to a single request and returns a traceable run ID and source list. This first release is sequential, synchronous and intentionally does not allow agents to invoke arbitrary tools or mutate external systems.

## RAG evaluation
`POST /api/v1/evaluations/answer` accepts question, expectedAnswer and actualAnswer. It reports lexical token precision, recall and F1. This is a deterministic regression baseline, not a semantic quality score, factuality judge or substitute for human review. Build a versioned golden dataset and run it in CI as a next step.

## Observability
The application already exposes Spring Boot Actuator and Micrometer metrics. Configure an OpenTelemetry Java agent or Spring Boot OpenTelemetry support at deployment, export OTLP to the organization's collector, and propagate W3C trace context through gateway and model-provider calls. Do not record prompts, completions, credentials or personal data as span attributes. The current PR does not claim automatic distributed tracing until exporter and collector configuration are supplied.

## Kubernetes
The `k8s/` directory provides namespace, Deployment, Service and CPU HPA starter manifests. Secrets are externalized to Kubernetes Secret references. Production still requires managed secret integration, ingress/TLS, network policies, workload identity, PDB, image provenance, vulnerability scanning, and tested disaster recovery.
