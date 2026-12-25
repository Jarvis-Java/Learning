# Incident response runbook

SEV-1: broad outage, tenant data exposure, credential compromise or uncontrolled spend. SEV-2: major feature unavailable or sustained SLO breach. SEV-3: degraded non-critical capability with a safe workaround.

## First response
1. Acknowledge the alert; assign incident commander and technical lead.
2. Record environment, release SHA, start time and correlation/trace IDs.
3. Check health, HTTP 5xx/latency, database pool, vector store, provider errors and budget rejections.
4. Preserve operational evidence; never copy prompts, documents, tokens or PII into incident channels.
5. Stop rollout or disable the affected optional capability when safe.

## Provider outage
Check provider status, timeout and retry metrics. Confirm credentials exist without printing them. Use bounded retries with jitter. Do not increase retries blindly.

## Retrieval degradation
Check vector store health, embedding dimensions, query latency and empty-result ratio. Never bypass tenant filters as a workaround.

## Spend spike
Apply provider-side spend caps, reduce request limits and disable expensive routes. Inspect authorized aggregate usage only.

## Suspected tenant isolation issue
Treat as SEV-1. Disable affected endpoints, preserve metadata-only audit evidence, restrict access and follow security/privacy incident procedures.

## Recovery
Validate health, authentication, tenant isolation, rate limits, retrieval quality and error rates before restoring traffic. Record timeline, impact, root cause and corrective-action owners.