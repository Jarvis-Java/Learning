CREATE TABLE payment_intent (
 id UUID PRIMARY KEY, order_id UUID NOT NULL, provider VARCHAR(40) NOT NULL,
 provider_reference VARCHAR(180), amount NUMERIC(14,2) NOT NULL CHECK(amount > 0),
 currency CHAR(3) NOT NULL, status VARCHAR(30) NOT NULL,
 idempotency_key VARCHAR(150) NOT NULL UNIQUE, created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE TABLE payment_webhook_inbox (
 id UUID PRIMARY KEY, provider VARCHAR(40) NOT NULL, provider_event_id VARCHAR(180) NOT NULL,
 signature_valid BOOLEAN NOT NULL, payload JSONB NOT NULL, received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
 processed_at TIMESTAMPTZ, UNIQUE(provider,provider_event_id)
);
