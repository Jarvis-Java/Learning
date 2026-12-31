package com.amit.aiassistant.feedback;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FeedbackAnalyticsQueryBudgetRetentionJobTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-30T02:20:00Z"), ZoneOffset.UTC);

    @Test
    void scheduledCleanupUsesConfiguredUtcRetentionCutoff() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, CLOCK, new SimpleMeterRegistry());

        job.cleanupExpiredCounters();
        verify(jdbc).update(org.mockito.ArgumentMatchers.contains("usage_day < ?"),
                eq(LocalDate.parse("2026-10-01")));
    }

    @Test
    void rejectsRetentionThatCouldEraseRecentOperationalEvidence() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        assertThrows(IllegalArgumentException.class,
                () -> new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 6, CLOCK, new SimpleMeterRegistry()));
        assertThrows(IllegalArgumentException.class,
                () -> new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 3651, CLOCK, new SimpleMeterRegistry()));
    }

    @Test
    void cleanupIsStrictlyBeforeCutoffAndDoesNotDeleteBoundaryDay() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, CLOCK, new SimpleMeterRegistry());

        job.purgeBefore(LocalDate.parse("2026-10-01"));

        verify(jdbc).update(org.mockito.ArgumentMatchers.contains("usage_day < ?"),
                eq(LocalDate.parse("2026-10-01")));
    }

    @Test
    void recordsSuccessfulRunsDeletedRowsAndDuration() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.update(org.mockito.ArgumentMatchers.anyString(), eq(LocalDate.parse("2026-10-01"))))
                .thenReturn(12);
        var meters = new SimpleMeterRegistry();
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, CLOCK, meters);

        job.cleanupExpiredCounters();

        assertEquals(1.0, meters.get("feedback.analytics.query_budget.cleanup.runs")
                .tag("outcome", "success").counter().count());
        assertEquals(12.0, meters.get("feedback.analytics.query_budget.cleanup.deleted.rows")
                .counter().count());
        assertEquals(1, meters.get("feedback.analytics.query_budget.cleanup.duration")
                .timer().count());
    }

    @Test
    void recordsFailureAndDurationBeforePropagatingDatabaseError() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.update(org.mockito.ArgumentMatchers.anyString(), eq(LocalDate.parse("2026-10-01"))))
                .thenThrow(new IllegalStateException("database unavailable"));
        var meters = new SimpleMeterRegistry();
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, CLOCK, meters);

        assertThrows(IllegalStateException.class, job::cleanupExpiredCounters);

        assertEquals(1.0, meters.get("feedback.analytics.query_budget.cleanup.runs")
                .tag("outcome", "failure").counter().count());
        assertEquals(1, meters.get("feedback.analytics.query_budget.cleanup.duration")
                .timer().count());
    }
}
