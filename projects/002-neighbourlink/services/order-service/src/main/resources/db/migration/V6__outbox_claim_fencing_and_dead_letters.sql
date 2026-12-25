ALTER TABLE outbox_event
    ADD COLUMN claim_token UUID,
    ADD COLUMN max_attempts INTEGER NOT NULL DEFAULT 12,
    ADD COLUMN dead_lettered_at TIMESTAMPTZ,
    ADD CONSTRAINT ck_outbox_attempt_limits CHECK (attempts >= 0 AND max_attempts > 0);

CREATE INDEX idx_outbox_dead_lettered
    ON outbox_event(dead_lettered_at, created_at)
    WHERE dead_lettered_at IS NOT NULL;

UPDATE outbox_event
   SET dead_lettered_at = now()
 WHERE published_at IS NULL
   AND attempts >= max_attempts
   AND dead_lettered_at IS NULL;
