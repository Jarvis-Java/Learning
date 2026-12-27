-- Atomic per-principal UTC-day query budget for sensitive aggregate analytics.
CREATE TABLE feedback_analytics_query_budget (
    principal VARCHAR(200) NOT NULL,
    usage_day DATE NOT NULL,
    query_count INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT pk_feedback_analytics_query_budget PRIMARY KEY (principal, usage_day),
    CONSTRAINT ck_feedback_analytics_query_budget_count CHECK (query_count BETWEEN 1 AND 20)
);

CREATE INDEX ix_feedback_analytics_query_budget_updated
    ON feedback_analytics_query_budget (updated_at);
