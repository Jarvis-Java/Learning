CREATE TABLE lessons (
    id UUID PRIMARY KEY,
    slug VARCHAR(120) NOT NULL UNIQUE,
    title VARCHAR(180) NOT NULL,
    summary VARCHAR(500) NOT NULL,
    category VARCHAR(40) NOT NULL,
    level VARCHAR(30) NOT NULL,
    duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
    scene_config JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO lessons (id, slug, title, summary, category, level, duration_minutes, scene_config)
VALUES (
 '8a6a8a1a-7f3d-4e0b-9b9e-1c2a3d4e5f60',
 'api-gateway-request-flow',
 'Inside an API Gateway',
 'Follow a request through edge routing, authentication, an order service and PostgreSQL.',
 'API ARCHITECTURE', 'FOUNDATION', 12,
 '{
   "version": 1,
   "nodes": [
     {"id":"client","label":"CLIENT","kind":"client","x":8,"y":50,"detail":"Browser or mobile app creates an HTTPS request."},
     {"id":"gateway","label":"API GATEWAY","kind":"gateway","x":35,"y":50,"detail":"Validates credentials, applies rate limits and routes the request."},
     {"id":"service","label":"ORDER SERVICE","kind":"service","x":64,"y":50,"detail":"Executes business rules and coordinates persistence."},
     {"id":"database","label":"POSTGRESQL","kind":"database","x":91,"y":50,"detail":"Stores the order and returns the query result."}
   ],
   "events": [
     {"id":"request","from":"client","to":"gateway","label":"HTTPS request","durationMs":1200,"explanation":"The client sends an HTTPS request with an access token."},
     {"id":"auth","from":"gateway","to":"service","label":"Authenticated request","durationMs":1500,"explanation":"The gateway validates the token, checks the rate limit and forwards the request."},
     {"id":"query","from":"service","to":"database","label":"INSERT order","durationMs":1700,"explanation":"The order service validates the command and persists the order."},
     {"id":"response","from":"database","to":"client","label":"201 Created","durationMs":1800,"explanation":"The service returns the created order and the gateway sends the response to the client."}
   ]
 }'::jsonb
);
