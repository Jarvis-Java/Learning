# Product requirements and role journeys

## Customer
Find stores using GPS or manual locality/pincode; filter category, open now, distance and availability; compare price/stock freshness; add products; select pickup/delivery; pay; track; chat/contact; rate; raise support case.

## Merchant owner
Register business and legal details; verify identity/business; create branches and service zones; invite staff; manage hours/catalogue/prices; connect stock; accept orders; manage substitutions/refunds; review sales and payout reconciliation.

## Store operator
View order queue; accept/reject with reason; reserve/prepare items; mark ready; hand off to delivery partner; record substitutions and stock counts.

## Delivery partner
Complete onboarding and documents; set availability; accept job; view only assigned pickup/drop data; update pickup, in-transit and delivered status; capture proof with customer consent.

## Support
Search order and merchant records with least privilege; handle disputes/refund requests; add case notes; escalate; all actions audited.

## Platform administrator
Review merchant onboarding; manage taxonomy/service zones; suspend fraudulent accounts; configure fees/feature flags; review system health.

## Finance auditor
View settlement/reconciliation records, refunds and adjustments; cannot alter merchant catalogue or customer orders.

## Functional invariants
- Stock cannot be oversold; reservations expire and release.
- Orders preserve product and price snapshots.
- Every command is idempotent where retried.
- A payment webhook is processed at most once for a provider event ID.
- Customer live location is shared only with consent and for active fulfilment.
- Tenant data never crosses merchant boundary.
