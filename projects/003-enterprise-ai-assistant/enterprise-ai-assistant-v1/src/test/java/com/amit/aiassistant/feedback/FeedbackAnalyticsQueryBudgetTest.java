package com.amit.aiassistant.feedback;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FeedbackAnalyticsQueryBudgetTest {
    private static final Clock UTC = Clock.fixed(Instant.parse("2026-12-27T00:30:00Z"), ZoneOffset.UTC);

    @Test
    void atomicallyConsumesBudgetForUtcDay() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(contains("ON CONFLICT"), any(org.springframework.jdbc.core.RowMapper.class),
                eq("admin"), eq(java.time.LocalDate.parse("2026-12-27")),
                eq(FeedbackAnalyticsQueryBudget.DAILY_LIMIT))).thenReturn(List.of(1));

        new FeedbackAnalyticsQueryBudget(jdbc, UTC).consume("admin");

        verify(jdbc).query(contains("WHERE feedback_analytics_query_budget.query_count < ?"),
                any(org.springframework.jdbc.core.RowMapper.class), eq("admin"),
                eq(java.time.LocalDate.parse("2026-12-27")), eq(20));
    }

    @Test
    void rejectsWhenDatabaseReportsExhaustedBudget() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(contains("ON CONFLICT"), any(org.springframework.jdbc.core.RowMapper.class),
                anyString(), any(java.time.LocalDate.class), anyInt())).thenReturn(List.of());

        var error = assertThrows(ResponseStatusException.class,
                () -> new FeedbackAnalyticsQueryBudget(jdbc, UTC).consume("admin"));
        assertEquals(429, error.getStatusCode().value());
    }

    @Test
    void rejectsInvalidPrincipalBeforeDatabaseAccess() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        assertThrows(IllegalArgumentException.class,
                () -> new FeedbackAnalyticsQueryBudget(jdbc, UTC).consume(" "));
        verifyNoInteractions(jdbc);
    }
}
