CREATE TABLE inventory_balance (
 id UUID PRIMARY KEY, merchant_id UUID NOT NULL, store_id UUID NOT NULL, sku VARCHAR(100) NOT NULL,
 on_hand BIGINT NOT NULL CHECK(on_hand >= 0), reserved BIGINT NOT NULL DEFAULT 0 CHECK(reserved >= 0),
 version BIGINT NOT NULL DEFAULT 0, UNIQUE(store_id,sku), CHECK(reserved <= on_hand)
);
CREATE TABLE stock_ledger (
 id UUID PRIMARY KEY, store_id UUID NOT NULL, sku VARCHAR(100) NOT NULL,
 movement_type VARCHAR(30) NOT NULL, quantity BIGINT NOT NULL CHECK(quantity > 0),
 reference_id UUID, idempotency_key VARCHAR(150) NOT NULL UNIQUE, actor_id UUID NOT NULL,
 occurred_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE stock_reservation (
 id UUID PRIMARY KEY, order_id UUID NOT NULL, store_id UUID NOT NULL, sku VARCHAR(100) NOT NULL,
 quantity BIGINT NOT NULL CHECK(quantity > 0), status VARCHAR(20) NOT NULL,
 expires_at TIMESTAMPTZ NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 UNIQUE(order_id,sku)
);
