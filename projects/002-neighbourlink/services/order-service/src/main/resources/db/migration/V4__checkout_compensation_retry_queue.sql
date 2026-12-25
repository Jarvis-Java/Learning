CREATE TABLE checkout_compensation_task (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES checkout_saga(order_id),
    action_type VARCHAR(40) NOT NULL,
    dedupe_key VARCHAR(180) NOT NULL,
    payload JSONB NOT NULL,
    state VARCHAR(20) NOT NULL,
    attempts INTEGER NOT NULL DEFAULT 0,
    max_attempts INTEGER NOT NULL DEFAULT 8,
    next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    claimed_by VARCHAR(180),
    claimed_until TIMESTAMPTZ,
    last_error TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT uq_checkout_compensation_task UNIQUE(order_id, action_type, dedupe_key),
    CONSTRAINT ck_checkout_compensation_state CHECK (state IN ('PENDING','IN_PROGRESS','COMPLETED','EXHAUSTED')),
    CONSTRAINT ck_checkout_compensation_attempts CHECK (attempts >= 0 AND max_attempts > 0)
);

CREATE INDEX idx_checkout_compensation_due
    ON checkout_compensation_task(state, next_attempt_at, created_at)
    WHERE state IN ('PENDING','IN_PROGRESS');
