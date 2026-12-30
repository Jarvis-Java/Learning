-- Supports bounded, scheduled deletion of expired per-principal daily counters.
CREATE INDEX ix_feedback_analytics_query_budget_usage_day
    ON feedback_analytics_query_budget (usage_day);
