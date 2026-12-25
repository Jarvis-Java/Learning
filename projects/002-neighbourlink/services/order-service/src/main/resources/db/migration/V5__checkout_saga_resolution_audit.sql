CREATE TABLE checkout_saga_resolution_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES checkout_saga(order_id),
    actor VARCHAR(180) NOT NULL,
    resolution TEXT NOT NULL,
    exhausted_task_count INTEGER NOT NULL DEFAULT 0,
    resolved_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_saga_resolution_exhausted_count CHECK (exhausted_task_count >= 0)
);

CREATE INDEX idx_saga_resolution_audit_order
    ON checkout_saga_resolution_audit(order_id, resolved_at DESC);
