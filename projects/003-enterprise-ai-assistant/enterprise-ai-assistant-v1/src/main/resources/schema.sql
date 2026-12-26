CREATE TABLE IF NOT EXISTS conversations (
  id VARCHAR(36) PRIMARY KEY,
  owner VARCHAR(120) NOT NULL,
  title VARCHAR(250) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_conversations_owner_updated ON conversations(owner, updated_at DESC);
CREATE TABLE IF NOT EXISTS chat_messages (
  id BIGSERIAL PRIMARY KEY,
  conversation_id VARCHAR(36) NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  role VARCHAR(20) NOT NULL CHECK (role IN ('USER','ASSISTANT')),
  content TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_chat_messages_conversation ON chat_messages(conversation_id, id);

CREATE TABLE IF NOT EXISTS ai_token_usage (
  owner VARCHAR(200) NOT NULL,
  usage_date DATE NOT NULL,
  used_tokens BIGINT NOT NULL DEFAULT 0 CHECK (used_tokens >= 0),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY(owner, usage_date)
);
CREATE INDEX IF NOT EXISTS idx_ai_token_usage_date_tokens ON ai_token_usage(usage_date, used_tokens DESC);
CREATE TABLE IF NOT EXISTS ai_token_usage_events (
  id BIGSERIAL PRIMARY KEY,
  owner VARCHAR(200) NOT NULL,
  usage_date DATE NOT NULL,
  operation VARCHAR(40) NOT NULL,
  estimated_tokens BIGINT NOT NULL CHECK (estimated_tokens >= 0),
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_ai_token_usage_events_owner_date ON ai_token_usage_events(owner, usage_date);

CREATE TABLE IF NOT EXISTS audit_events (
  id BIGSERIAL PRIMARY KEY,
  principal VARCHAR(200) NOT NULL,
  action VARCHAR(80) NOT NULL,
  resource_type VARCHAR(80),
  resource_id VARCHAR(200),
  outcome VARCHAR(30) NOT NULL,
  correlation_id VARCHAR(64),
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_audit_events_principal_created ON audit_events(principal, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_events_action_created ON audit_events(action, created_at DESC);

CREATE TABLE IF NOT EXISTS assistant_feedback (
  id BIGSERIAL PRIMARY KEY,
  message_id BIGINT NOT NULL UNIQUE REFERENCES chat_messages(id) ON DELETE CASCADE,
  conversation_id VARCHAR(36) NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
  owner VARCHAR(200) NOT NULL,
  rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
  category VARCHAR(40) NOT NULL DEFAULT 'GENERAL',
  comment VARCHAR(1000),
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_assistant_feedback_owner_updated ON assistant_feedback(owner, updated_at DESC);
CREATE INDEX IF NOT EXISTS idx_assistant_feedback_owner_rating ON assistant_feedback(owner, rating);

CREATE TABLE IF NOT EXISTS conversation_legal_holds (
  id UUID PRIMARY KEY,
  conversation_id VARCHAR(36) NOT NULL,
  reason VARCHAR(500) NOT NULL,
  legal_reference VARCHAR(160) NOT NULL,
  created_by VARCHAR(200) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  released_by VARCHAR(200),
  released_at TIMESTAMPTZ,
  release_reason VARCHAR(500),
  CHECK ((released_at IS NULL AND released_by IS NULL AND release_reason IS NULL)
      OR (released_at IS NOT NULL AND released_by IS NOT NULL AND release_reason IS NOT NULL))
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_conversation_active_legal_hold
  ON conversation_legal_holds(conversation_id) WHERE released_at IS NULL;
CREATE INDEX IF NOT EXISTS idx_conversation_legal_holds_active
  ON conversation_legal_holds(created_at) WHERE released_at IS NULL;

-- Extracted content is retained until publication/review retention policy removes it.
-- Its digest proves byte consistency, not that content is safe or trustworthy.
CREATE TABLE IF NOT EXISTS knowledge_documents (
  id UUID PRIMARY KEY,
  owner VARCHAR(200) NOT NULL,
  source VARCHAR(200) NOT NULL,
  content_type VARCHAR(80) NOT NULL CHECK (content_type IN ('text/plain','application/pdf')),
  content_text TEXT NOT NULL,
  content_sha256 CHAR(64) NOT NULL,
  status VARCHAR(20) NOT NULL CHECK (status IN ('SUBMITTED','APPROVED','REJECTED','PUBLISHED')),
  submitted_by VARCHAR(200) NOT NULL,
  submitted_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
  reviewed_by VARCHAR(200),
  reviewed_at TIMESTAMPTZ,
  review_reason VARCHAR(500),
  published_at TIMESTAMPTZ,
  chunk_count INTEGER NOT NULL DEFAULT 0 CHECK (chunk_count >= 0),
  version INTEGER NOT NULL DEFAULT 1 CHECK (version > 0),
  CHECK ((status = 'SUBMITTED' AND reviewed_at IS NULL AND reviewed_by IS NULL)
      OR (status <> 'SUBMITTED' AND reviewed_at IS NOT NULL AND reviewed_by IS NOT NULL)),
  CHECK ((status = 'PUBLISHED' AND published_at IS NOT NULL)
      OR (status <> 'PUBLISHED' AND published_at IS NULL))
);
CREATE INDEX IF NOT EXISTS idx_knowledge_documents_owner_submitted
  ON knowledge_documents(owner, submitted_at DESC, id DESC);
CREATE INDEX IF NOT EXISTS idx_knowledge_documents_review_queue
  ON knowledge_documents(submitted_at, id) WHERE status = 'SUBMITTED';
CREATE UNIQUE INDEX IF NOT EXISTS uq_knowledge_documents_owner_digest
  ON knowledge_documents(owner, content_sha256);
