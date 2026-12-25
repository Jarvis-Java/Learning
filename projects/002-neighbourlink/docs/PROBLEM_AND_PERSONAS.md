# Problem, outcomes and personas

## Problem
Independent neighbourhood retailers have fragmented digital presence. Customers call multiple stores to check availability; merchants maintain stock in notebooks or disconnected systems; delivery and order status are communicated manually. This creates search friction, lost sales and poor fulfilment visibility.

## Target users
- Customer: discovers nearby stores, searches products, checks availability, places an order and tracks fulfilment.
- Merchant owner: onboards a business, verifies branches, manages catalogue, stock, pricing, operating hours and orders.
- Store operator: accepts/rejects orders, updates preparation status and handles substitutions.
- Delivery partner: receives assigned jobs, updates pickup/drop status and shares location with consent.
- Platform support: handles merchant verification, disputes, refunds and abuse reports.
- Platform administrator: configures tenants, roles, categories, service zones, fees and feature flags.
- Finance/auditor: reconciles payment events, refunds and immutable audit records.

## Success metrics
- Search-to-store-click conversion; product availability accuracy; order acceptance latency; cancellation rate; on-time fulfilment; merchant activation; repeat purchase rate; API p95 latency; payment reconciliation variance.

## Constraints
- Location permission is optional; allow manual locality/pincode search.
- Do not expose exact customer location to merchants before an order requires it.
- Stock reservation and order placement must be concurrency-safe.
- Payment and messaging providers must be replaceable.
- Demo data is synthetic and must never be mistaken for live inventory.
