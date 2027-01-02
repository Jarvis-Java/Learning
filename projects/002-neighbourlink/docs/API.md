# NeighbourLink API overview

All application APIs are accessed through the API Gateway at `http://localhost:8080` and require a Keycloak access token unless explicitly documented as a health endpoint. Backend service ports are private to the Compose network.

## Identity and discovery

- `GET /api/v1/identity/me` — current signed-in profile, tenant claim and realm roles.
- `GET /api/v1/discovery/stores?lat=18.559&lon=73.807&radiusKm=8&limit=30` — nearby stores.
- `GET /api/v1/discovery/stores/{storeId}` — store details and authoritative merchant association.

## Customer catalogue and checkout

- `GET /api/v1/catalog/stores/{storeId}/products` — active catalogue items and server prices.
- `POST /api/v1/checkout` — create a sandbox checkout. Requires an `Idempotency-Key` header.

Example checkout body:

```json
{
  "storeId": "41000000-0000-0000-0000-000000000001",
  "dropLatitude": 18.56,
  "dropLongitude": 73.80,
  "lines": [
    { "sku": "RICE-5KG", "quantity": 1 },
    { "sku": "MILK-1L", "quantity": 2 }
  ]
}
```

The server derives customer ID and tenant ID from the validated JWT, resolves the merchant from Discovery, and retrieves authoritative product names/prices/currency from Catalog. Client-supplied prices, merchant IDs, customer IDs and tenant IDs are not accepted as checkout authority. Duplicate SKUs are rejected; each line quantity must be positive.

The orchestrator creates an order, reserves inventory, authorizes a sandbox payment, creates a delivery job and queues an in-app notification. It attempts compensating refund, delivery cancellation and inventory release on downstream failure. The saga is still synchronous and compensation recovery is not yet durable across process crashes; treat this as a demo vertical slice.

## Merchant operations

- `POST /api/v1/merchants` — onboard merchant using the authenticated user as owner. Body: `{ "businessName": "Example Store", "phone": "+919999999999" }`.
- `GET /api/v1/merchants/{merchantId}` — owner or platform admin.
- `GET /api/v1/merchants/{merchantId}/stores` — owner or platform admin.
- `POST /api/v1/merchants/{merchantId}/stores` — add a store after merchant approval.
- `PATCH /api/v1/merchants/{merchantId}/status` — platform admin only; `ACTIVE` or `REJECTED`.
- `POST /api/v1/catalog/stores/{storeId}/products` — approved merchant owner or platform admin.
- `PUT /api/v1/catalog/stores/{storeId}/products/{productId}` — update an active product.
- `DELETE /api/v1/catalog/stores/{storeId}/products/{productId}` — soft-deactivate a product. The catalog service verifies store ownership against the Merchant Service.

## Inventory and orders

- `GET /api/v1/inventory/stores/{storeId}/skus/{sku}` — available stock.
- `POST /api/v1/inventory/stores/{storeId}/skus/{sku}/adjustments` — stock adjustment with `Idempotency-Key` and `{ "delta": 10 }` or a negative delta.
- Reservation commands are used by the checkout orchestrator; direct reservation endpoints are restricted by gateway role policy. Unconfirmed reservations expire after 15 minutes.
- `GET /api/v1/orders/{orderId}` — order owner, support or platform admin.
- Direct `POST /api/v1/orders` is denied at the gateway; customers must use checkout orchestration.

## Payment, fulfillment and notifications

- Payment authorization/refund endpoints are sandbox operations and restricted to finance/platform roles at the gateway; checkout invokes them internally.
- `GET /api/v1/fulfillment/jobs/available` and `POST /api/v1/fulfillment/jobs/{jobId}/accept` — delivery partner job discovery/acceptance.
- `POST /api/v1/fulfillment/jobs/{jobId}/assign` — store operator/platform admin dispatch.
- `POST /api/v1/fulfillment/jobs/{jobId}/status`, `POST /api/v1/fulfillment/jobs/{jobId}/locations`, `GET /api/v1/fulfillment/jobs/{jobId}`.
- `GET /api/v1/notifications/recipients/{recipientId}` — in-app notification queue. Provider-backed email/SMS delivery is not implemented.

See the OpenAPI YAML files under `api/` for the current contract draft. The API surface is not yet a complete production contract; endpoint authorization and integration tests remain release gates.
