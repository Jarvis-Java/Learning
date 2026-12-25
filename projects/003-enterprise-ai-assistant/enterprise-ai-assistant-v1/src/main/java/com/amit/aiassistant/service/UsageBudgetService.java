package com.amit.aiassistant.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;

@Service
public class UsageBudgetService {
    private final JdbcTemplate jdbc;
    private final long dailyTokenLimit;

    public UsageBudgetService(JdbcTemplate jdbc,
            @Value("${app.limits.daily-token-budget:100000}") long dailyTokenLimit) {
        if (dailyTokenLimit < 1) throw new IllegalArgumentException("daily-token-budget must be positive");
        this.jdbc = jdbc;
        this.dailyTokenLimit = dailyTokenLimit;
    }

    public void recordEstimatedUsage(String principal, String operation, long tokens) {
        if (principal == null || principal.isBlank() || tokens < 0) {
            throw new IllegalArgumentException("Invalid usage record");
        }
        if (tokens == 0) return;
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        try {
            jdbc.queryForObject("""
                    INSERT INTO ai_token_usage(owner, usage_date, used_tokens)
                    VALUES (?, ?, ?)
                    ON CONFLICT (owner, usage_date)
                    DO UPDATE SET used_tokens = ai_token_usage.used_tokens + EXCLUDED.used_tokens,
                                  updated_at = CURRENT_TIMESTAMP
                    WHERE ai_token_usage.used_tokens + EXCLUDED.used_tokens <= ?
                    RETURNING used_tokens
                    """, Long.class, principal, today, tokens, dailyTokenLimit);
        } catch (org.springframework.dao.EmptyResultDataAccessException ex) {
            throw new TokenBudgetExceededException("Daily estimated token budget exceeded");
        }
        jdbc.update("""
                INSERT INTO ai_token_usage_events(owner, usage_date, operation, estimated_tokens)
                VALUES (?, ?, ?, ?)
                """, principal, today, operation, tokens);
    }

    public Map<String, Object> usageForToday(String principal) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        return jdbc.queryForMap("""
                SELECT ? AS usage_date,
                       COALESCE((SELECT used_tokens FROM ai_token_usage
                                 WHERE owner = ? AND usage_date = ?), 0) AS used_tokens,
                       ?::bigint AS daily_limit,
                       GREATEST(?::bigint - COALESCE((SELECT used_tokens FROM ai_token_usage
                                 WHERE owner = ? AND usage_date = ?), 0), 0) AS remaining_tokens
                """, today, principal, today, dailyTokenLimit, dailyTokenLimit, principal, today);
    }

    public java.util.List<Map<String, Object>> topUsage(int limit) {
        if (limit < 1 || limit > 100) throw new IllegalArgumentException("limit must be between 1 and 100");
        return jdbc.queryForList("""
                SELECT owner, usage_date, used_tokens
                FROM ai_token_usage
                WHERE usage_date = ?
                ORDER BY used_tokens DESC LIMIT ?
                """, LocalDate.now(ZoneOffset.UTC), limit);
    }

    public long estimateTokens(String text) {
        if (text == null || text.isBlank()) return 0;
        return Math.max(1, (text.length() + 3L) / 4L);
    }

    public static class TokenBudgetExceededException extends RuntimeException {
        public TokenBudgetExceededException(String message) { super(message); }
    }
}
