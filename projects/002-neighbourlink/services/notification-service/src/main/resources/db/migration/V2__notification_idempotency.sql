ALTER TABLE notification ADD COLUMN idempotency_key VARCHAR(150) UNIQUE;
