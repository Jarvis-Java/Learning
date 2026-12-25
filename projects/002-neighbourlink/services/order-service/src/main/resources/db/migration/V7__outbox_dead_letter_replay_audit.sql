CREATE TABLE outbox_replay_audit (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    event_id UUID NOT NULL,
    actor VARCHAR(255) NOT NULL,
    reason VARCHAR(1000) NOT NULL,
    attempts_before INTEGER NOT NULL,
    replayed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_outbox_replay_audit_event_time
    ON outbox_replay_audit(event_id, replayed_at DESC);
