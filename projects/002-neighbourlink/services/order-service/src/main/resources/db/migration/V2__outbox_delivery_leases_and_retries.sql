ALTER TABLE outbox_event
    ADD COLUMN next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    ADD COLUMN claimed_until TIMESTAMPTZ,
    ADD COLUMN last_error TEXT;

CREATE INDEX idx_outbox_ready
    ON outbox_event(next_attempt_at, created_at)
    WHERE published_at IS NULL;
