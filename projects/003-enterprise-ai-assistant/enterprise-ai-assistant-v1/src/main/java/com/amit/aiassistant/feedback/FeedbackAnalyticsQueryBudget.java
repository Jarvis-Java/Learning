package com.amit.aiassistant.feedback;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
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
        validatePrincipal(principal);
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

    public FeedbackAnalyticsQueryBudgetStatus status(String principal) {
        validatePrincipal(principal);
        LocalDate today = LocalDate.now(clock);
        List<Integer> counts = jdbc.query("""
                SELECT query_count
                FROM feedback_analytics_query_budget
                WHERE principal = ? AND usage_day = ?
                """, (rs, row) -> rs.getInt(1), principal, today);
        int used = counts.isEmpty() ? 0 : counts.getFirst();
        int remaining = Math.max(0, DAILY_LIMIT - used);
        OffsetDateTime resetsAt = today.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        return new FeedbackAnalyticsQueryBudgetStatus(today, DAILY_LIMIT, used, remaining, resetsAt);
    }

    private static void validatePrincipal(String principal) {
        if (principal == null || principal.isBlank() || principal.length() > 200) {
            throw new IllegalArgumentException("A valid authenticated principal is required");
        }
    }
}
