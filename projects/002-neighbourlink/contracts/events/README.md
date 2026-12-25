# Domain event contracts

Events are versioned, immutable facts. Every envelope includes `eventId`, `eventType`, `eventVersion`, `occurredAt`, `tenantId`, `correlationId`, `causationId`, `aggregateId` and `payload`.

Consumers must:
- validate schema version;
- persist inbox/event ID before side effects;
- be idempotent on duplicate delivery;
- retry transient failures with bounded exponential backoff and jitter;
- route poison messages to a dead-letter topic;
- avoid putting secrets, payment card data or unnecessary PII in event payloads.

Initial event names: `MerchantVerified.v1`, `StorePublished.v1`, `InventoryReserved.v1`, `InventoryReservationExpired.v1`, `OrderPlaced.v1`, `OrderAccepted.v1`, `PaymentAuthorized.v1`, `PaymentFailed.v1`, `DeliveryAssigned.v1`, `DeliveryCompleted.v1`, `NotificationRequested.v1`.
