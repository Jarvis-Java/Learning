CREATE TABLE delivery_job (
 id UUID PRIMARY KEY, order_id UUID NOT NULL UNIQUE, merchant_id UUID NOT NULL,
 delivery_partner_id UUID, status VARCHAR(30) NOT NULL, pickup_lat DOUBLE PRECISION,
 pickup_lon DOUBLE PRECISION, drop_lat DOUBLE PRECISION, drop_lon DOUBLE PRECISION,
 accepted_at TIMESTAMPTZ, delivered_at TIMESTAMPTZ, version BIGINT NOT NULL DEFAULT 0
);
CREATE TABLE delivery_location_event (
 id UUID PRIMARY KEY, job_id UUID NOT NULL REFERENCES delivery_job(id),
 latitude DOUBLE PRECISION NOT NULL, longitude DOUBLE PRECISION NOT NULL,
 accuracy_m DOUBLE PRECISION, recorded_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_delivery_location_job_time ON delivery_location_event(job_id,recorded_at DESC);
