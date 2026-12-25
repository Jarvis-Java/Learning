# Operations model

## Proposed SLOs (targets, not measured)
- Discovery API availability 99.9%; p95 under 400 ms at agreed load.
- Checkout orchestration availability 99.9%; p95 under 2 s excluding provider latency.
- Payment webhook processing 99.95%; duplicate event side effects = 0.
- Notification enqueue success 99.9%; delivery latency measured separately by provider.

## Required runbooks
- Database unavailable: degrade reads safely; pause checkout; fail closed for stock/payment writes.
- Kafka backlog: inspect consumer lag, scale consumers, inspect poison messages, replay after fix.
- Payment mismatch: freeze automatic retry, reconcile provider events, preserve audit evidence.
- Inventory drift: pause SKU, reconcile ledger and physical count, append audited correction.
- Delivery tracking privacy incident: revoke access, stop sharing, preserve incident records.
- Identity provider outage: do not bypass auth; use documented break-glass with audit.

## Reliability requirements
Define RPO/RTO with business owners, test backups/restores, perform chaos drills, set queue retention and DLQ policies, publish incident severity matrix and escalation paths.
