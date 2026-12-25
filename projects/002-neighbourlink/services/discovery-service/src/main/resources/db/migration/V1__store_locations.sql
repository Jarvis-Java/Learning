CREATE EXTENSION IF NOT EXISTS postgis;
CREATE TABLE store_locations (
 id UUID PRIMARY KEY, merchant_id UUID NOT NULL, store_name VARCHAR(180) NOT NULL,
 category VARCHAR(80) NOT NULL, address VARCHAR(500) NOT NULL,
 latitude DOUBLE PRECISION NOT NULL, longitude DOUBLE PRECISION NOT NULL,
 location GEOGRAPHY(POINT,4326) NOT NULL, discoverable BOOLEAN NOT NULL DEFAULT TRUE,
 updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_store_locations_geog ON store_locations USING GIST(location);
CREATE INDEX idx_store_locations_category ON store_locations(category) WHERE discoverable=true;
