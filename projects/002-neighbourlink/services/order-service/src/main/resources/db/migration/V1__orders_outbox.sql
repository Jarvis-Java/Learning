CREATE TABLE customer_order (
 id UUID PRIMARY KEY, tenant_id UUID NOT NULL, customer_id UUID NOT NULL, store_id UUID NOT NULL,
 status VARCHAR(40) NOT NULL, currency CHAR(3) NOT NULL, total_amount NUMERIC(14,2) NOT NULL CHECK(total_amount >= 0),
 idempotency_key VARCHAR(150) NOT NULL UNIQUE, version BIGINT NOT NULL DEFAULT 0,
 created_at TIMESTAMPTZ NOT NULL DEFAULT now(), updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE order_line (
 id UUID PRIMARY KEY, order_id UUID NOT NULL REFERENCES customer_order(id),
 sku VARCHAR(100) NOT NULL, product_name_snapshot VARCHAR(180) NOT NULL,
 quantity INTEGER NOT NULL CHECK(quantity > 0), unit_price NUMERIC(14,2) NOT NULL CHECK(unit_price >= 0)
);
CREATE TABLE saga_step (
 id UUID PRIMARY KEY, order_id UUID NOT NULL REFERENCES customer_order(id),
 step_name VARCHAR(80) NOT NULL, state VARCHAR(20) NOT NULL, attempts INTEGER NOT NULL DEFAULT 0,
 last_error TEXT, updated_at TIMESTAMPTZ NOT NULL DEFAULT now(), UNIQUE(order_id,step_name)
);
CREATE TABLE outbox_event (
 id UUID PRIMARY KEY, aggregate_type VARCHAR(80) NOT NULL, aggregate_id UUID NOT NULL,
 event_type VARCHAR(120) NOT NULL, payload JSONB NOT NULL, created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 published_at TIMESTAMPTZ, attempts INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_outbox_unpublished ON outbox_event(created_at) WHERE published_at IS NULL;
