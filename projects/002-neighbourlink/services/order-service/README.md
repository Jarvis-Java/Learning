# Order Service

Owns customer orders, immutable product/price snapshots, lifecycle transitions and the transactional outbox.

## Local API

Create an order (requires an idempotency key):

```http
POST /api/v1/orders
Idempotency-Key: checkout-session-123
Content-Type: application/json
```

```json
{
  "tenantId": "11111111-1111-1111-1111-111111111111",
  "customerId": "22222222-2222-2222-2222-222222222222",
  "storeId": "33333333-3333-3333-3333-333333333333",
  "currency": "INR",
  "lines": [
    {"sku":"RICE-5KG", "productName":"Rice 5 kg", "quantity":2, "unitPrice":349.00}
  ]
}
```

Advance the order with `POST /api/v1/orders/{orderId}/transitions` and body `{"target":"INVENTORY_RESERVED"}`. The lifecycle rejects invalid transitions with HTTP 409. Reusing an idempotency key returns the original order. Clients must not treat this endpoint as proof that stock or payment has been reserved; those cross-service saga steps are the next milestone.

## Reliability

Order writes and `outbox_event` inserts share one transaction. A separately deployed publisher/consumer is still required to publish outbox records to Kafka and mark them delivered. Do not publish directly to Kafka inside the order database transaction.
