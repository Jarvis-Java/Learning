CREATE TABLE checkout_saga (
    order_id UUID PRIMARY KEY REFERENCES customer_order(id),
    tenant_id UUID NOT NULL,
    customer_id UUID NOT NULL,
    state VARCHAR(32) NOT NULL,
    current_step VARCHAR(100) NOT NULL,
    last_error TEXT,
    resolution_note TEXT,
    resolved_by VARCHAR(180),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    CHECK (state IN ('RUNNING','COMPENSATION_REQUIRED','COMPENSATED','SUCCEEDED','RECOVERY_REQUIRED','MANUALLY_RESOLVED'))
);

CREATE TABLE checkout_saga_step (
    order_id UUID NOT NULL REFERENCES checkout_saga(order_id),
    step_name VARCHAR(100) NOT NULL,
    state VARCHAR(20) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    idempotency_key VARCHAR(180),
    last_error TEXT,
    started_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    PRIMARY KEY(order_id, step_name),
    CHECK (state IN ('RUNNING','SUCCEEDED','FAILED'))
);

CREATE INDEX idx_checkout_saga_recovery
    ON checkout_saga(state, updated_at)
    WHERE state IN ('RUNNING','COMPENSATION_REQUIRED','RECOVERY_REQUIRED');
