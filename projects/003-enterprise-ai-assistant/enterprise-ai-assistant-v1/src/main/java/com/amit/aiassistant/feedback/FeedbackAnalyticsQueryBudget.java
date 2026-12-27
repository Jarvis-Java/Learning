package com.amit.aiassistant.feedback;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Database-backed, per-administrator daily query budget. PostgreSQL's atomic
 * upsert serializes concurrent requests across application replicas.
 */
@Service
public class FeedbackAnalyticsQueryBudget {
    static final int DAILY_LIMIT = 20;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    public FeedbackAnalyticsQueryBudget(JdbcTemplate jdbc) {
        this(jdbc, Clock.systemUTC());
    }

    FeedbackAnalyticsQueryBudget(JdbcTemplate jdbc, Clock clock) {
        this.jdbc = jdbc;
        this.clock = clock;
    }

    public void consume(String principal) {
        if (principal == null || principal.isBlank() || principal.length() > 200) {
            throw new IllegalArgumentException("A valid authenticated principal is required");
        }
        List<Integer> updated = jdbc.query("""
                INSERT INTO feedback_analytics_query_budget (principal, usage_day, query_count, updated_at)
                VALUES (?, ?, 1, CURRENT_TIMESTAMP)
                ON CONFLICT (principal, usage_day)
                DO UPDATE SET query_count = feedback_analytics_query_budget.query_count + 1,
                              updated_at = CURRENT_TIMESTAMP
                WHERE feedback_analytics_query_budget.query_count < ?
                RETURNING query_count
                """, (rs, row) -> rs.getInt(1), principal, LocalDate.now(clock), DAILY_LIMIT);
        if (updated.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Daily feedback analytics query budget exhausted");
        }
    }
}
