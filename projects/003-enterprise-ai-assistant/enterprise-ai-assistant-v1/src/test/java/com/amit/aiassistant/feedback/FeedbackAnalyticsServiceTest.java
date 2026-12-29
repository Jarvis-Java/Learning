package com.amit.aiassistant.feedback;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FeedbackAnalyticsServiceTest {
    @Test
    void acceptsInclusiveNinetyDayWindow() {
        assertDoesNotThrow(() -> FeedbackAnalyticsService.validateRange(
                LocalDate.parse("2026-01-01"), LocalDate.parse("2026-03-31")));
    }

    @Test
    void rejectsRangeLongerThanNinetyDays() {
        assertThrows(ResponseStatusException.class, () -> FeedbackAnalyticsService.validateRange(
                LocalDate.parse("2026-01-01"), LocalDate.parse("2026-04-01")));
    }

    @Test
    void rejectsReversedOrMissingDates() {
        assertThrows(ResponseStatusException.class, () -> FeedbackAnalyticsService.validateRange(
                LocalDate.parse("2026-02-01"), LocalDate.parse("2026-01-31")));
        assertThrows(ResponseStatusException.class, () -> FeedbackAnalyticsService.validateRange(null,
                LocalDate.parse("2026-01-31")));
    }

    @Test
    void hidesDailyGroupsBelowMinimumCohort() {
        assertFalse(FeedbackAnalyticsService.isCohortVisible(4));
        assertTrue(FeedbackAnalyticsService.isCohortVisible(5));
        assertTrue(FeedbackAnalyticsService.isCohortVisible(6));
    }

    @Test
    @SuppressWarnings("unchecked")
    void enforcesMinimumCohortInDatabaseAggregation() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        new FeedbackAnalyticsService(jdbc).daily(LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-02"));

        verify(jdbc).query(contains("HAVING COUNT(*) >= ?"), any(RowMapper.class),
                any(java.sql.Timestamp.class), any(java.sql.Timestamp.class),
                eq(FeedbackAnalyticsService.MINIMUM_DAILY_COHORT));
    }

    @Test
    @SuppressWarnings("unchecked")
    void weeklyAggregationUsesUtcMondayBucketsAndSuppressesSmallCohortsInSql() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        new FeedbackAnalyticsService(jdbc).weekly(LocalDate.parse("2026-12-01"),
                LocalDate.parse("2026-12-31"));

        verify(jdbc).query(contains("date_trunc('week', created_at AT TIME ZONE 'UTC')"),
                any(RowMapper.class), any(java.sql.Timestamp.class), any(java.sql.Timestamp.class),
                eq(FeedbackAnalyticsService.MINIMUM_DAILY_COHORT));
        verify(jdbc).query(contains("HAVING COUNT(*) >= ?"), any(RowMapper.class),
                any(java.sql.Timestamp.class), any(java.sql.Timestamp.class),
                eq(FeedbackAnalyticsService.MINIMUM_DAILY_COHORT));
    }
}
