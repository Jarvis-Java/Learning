package com.amit.aiassistant.feedback;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class FeedbackAnalyticsQueryBudgetRetentionJobTest {
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-30T02:20:00Z"), ZoneOffset.UTC);

    @Test
    void scheduledCleanupUsesConfiguredUtcRetentionCutoff() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, CLOCK, new SimpleMeterRegistry());
        job.cleanupExpiredCounters();
        verify(jdbc).update(org.mockito.ArgumentMatchers.contains("usage_day < ?"), eq(LocalDate.parse("2026-10-01")), eq(500));
    }

    @Test
    void rejectsUnsafeRetentionAndBatchConfiguration() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        var meters = new SimpleMeterRegistry();
        assertThrows(IllegalArgumentException.class, () -> new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 6, CLOCK, meters));
        assertThrows(IllegalArgumentException.class, () -> new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 3651, CLOCK, meters));
        assertThrows(IllegalArgumentException.class, () -> new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, 0, 20, CLOCK, meters));
        assertThrows(IllegalArgumentException.class, () -> new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, 10_001, 20, CLOCK, meters));
        assertThrows(IllegalArgumentException.class, () -> new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, 500, 0, CLOCK, meters));
        assertThrows(IllegalArgumentException.class, () -> new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, 500, 1001, CLOCK, meters));
    }

    @Test
    void cleanupIsStrictlyBeforeCutoffAndDoesNotDeleteBoundaryDay() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, CLOCK, new SimpleMeterRegistry());
        job.purgeBefore(LocalDate.parse("2026-10-01"));
        verify(jdbc).update(org.mockito.ArgumentMatchers.contains("usage_day < ?"), eq(LocalDate.parse("2026-10-01")), eq(500));
    }

    @Test
    void drainsMultipleBatchesUntilTheFinalPartialBatch() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        LocalDate cutoff = LocalDate.parse("2026-10-01");
        when(jdbc.update(anyString(), eq(cutoff), eq(3))).thenReturn(3, 2);
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, 3, 5, CLOCK, new SimpleMeterRegistry());

        var result = job.purgeBefore(cutoff);

        assertEquals(5, result.deletedRows());
        assertEquals(2, result.batches());
        assertFalse(result.limitReached());
        verify(jdbc, times(2)).update(anyString(), eq(cutoff), eq(3));
    }

    @Test
    void stopsAtConfiguredBatchLimitAndReportsRemainingWork() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        LocalDate cutoff = LocalDate.parse("2026-10-01");
        when(jdbc.update(anyString(), eq(cutoff), eq(2))).thenReturn(2, 2);
        var meters = new SimpleMeterRegistry();
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, 2, 2, CLOCK, meters);

        var result = job.purgeBefore(cutoff);
        job.cleanupExpiredCounters();

        assertEquals(4, result.deletedRows());
        assertEquals(2, result.batches());
        assertTrue(result.limitReached());
        assertEquals(1.0, meters.get("feedback.analytics.query_budget.cleanup.limited").counter().count());
    }

    @Test
    void recordsSuccessfulRunsDeletedRowsAndDuration() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.update(anyString(), eq(LocalDate.parse("2026-10-01")), eq(500))).thenReturn(12);
        var meters = new SimpleMeterRegistry();
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, CLOCK, meters);
        job.cleanupExpiredCounters();
        assertEquals(1.0, meters.get("feedback.analytics.query_budget.cleanup.runs").tag("outcome", "success").counter().count());
        assertEquals(12.0, meters.get("feedback.analytics.query_budget.cleanup.deleted.rows").counter().count());
        assertEquals(1, meters.get("feedback.analytics.query_budget.cleanup.duration").timer().count());
    }

    @Test
    void recordsFailureAndDurationBeforePropagatingDatabaseError() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.update(anyString(), eq(LocalDate.parse("2026-10-01")), eq(500)))
                .thenThrow(new IllegalStateException("database unavailable"));
        var meters = new SimpleMeterRegistry();
        var job = new FeedbackAnalyticsQueryBudgetRetentionJob(jdbc, 90, CLOCK, meters);
        assertThrows(IllegalStateException.class, job::cleanupExpiredCounters);
        assertEquals(1.0, meters.get("feedback.analytics.query_budget.cleanup.runs").tag("outcome", "failure").counter().count());
        assertEquals(1, meters.get("feedback.analytics.query_budget.cleanup.duration").timer().count());
    }
}
