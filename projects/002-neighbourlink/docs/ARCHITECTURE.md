# NeighbourLink distributed architecture

## Bounded contexts and service ownership
| Service | Owns | Primary data |
|---|---|---|
| Identity | users, credentials federation, sessions, tenant membership, role grants | Keycloak realm/config; local membership store |
| Merchant | merchant legal profile, branches, verification, hours, service areas | merchant DB |
| Discovery | published store coordinates, searchable categories, discoverability | discovery DB + PostGIS |
| Catalog | products, variants, categories, price lists | catalog DB |
| Inventory | stock ledger, balance, reservation and expiry | inventory DB |
| Order | cart snapshot, order aggregate, saga state, outbox | order DB |
| Payment | payment intents, provider references, webhook inbox | payment DB |
| Fulfillment | delivery job, partner assignment, location events | fulfillment DB |
| Notification | templates, preference, delivery attempt, dead letter | notification DB |
| Gateway | routing, correlation, edge policy | stateless |

## Interaction styles
- Synchronous REST for user-driven reads and commands that need immediate validation.
- Kafka domain events for cross-context state propagation and notification.
- Transactional outbox in each producer DB; consumers use inbox/deduplication.
- Saga orchestration for checkout and compensation; no distributed database transaction.
- Redis is a cache/ephemeral coordination tool only; PostgreSQL remains source of truth.

## Checkout saga
1. Order service validates cart and creates PENDING order with idempotency key.
2. Inventory service reserves SKU quantities with expiry and returns reservation ID.
3. Payment service creates provider intent and authorizes payment.
4. Order service confirms reservation and moves order to ACCEPTED/PLACED according to merchant policy.
5. Fulfillment service creates delivery job after merchant accepts.
6. Notification service emits customer and merchant updates.
7. On failure, saga issues compensating release/refund actions; every step is idempotent and persisted.

## Resilience
Set explicit connect/read timeouts. Use bounded retries with jitter only for idempotent calls. Apply circuit breakers and bulkheads to provider dependencies. Use DLQs with alerting and replay tooling. Propagate trace/correlation IDs. Define per-service SLOs and queue lag budgets.

## Data consistency
Each service owns its database/schema. Cross-service joins are prohibited. Use event-driven projections for search/read models. Record immutable stock and payment events. Order lines store product name and price snapshots to preserve historical order truth.
