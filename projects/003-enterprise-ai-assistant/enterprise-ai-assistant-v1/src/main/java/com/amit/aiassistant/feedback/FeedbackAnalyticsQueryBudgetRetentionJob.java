package com.amit.aiassistant.feedback;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Removes expired per-principal analytics counters. The current and recent
 * UTC-day counters are retained so cleanup never affects an active budget.
 */
@Component
public class FeedbackAnalyticsQueryBudgetRetentionJob {
    private static final Logger log = LoggerFactory.getLogger(FeedbackAnalyticsQueryBudgetRetentionJob);
    private static final String METRIC_PREFIX = "feedback.analytics.query_budget.cleanup";
    private final JdbcTemplate jdbc;
    private final int retentionDays;
    private final Clock clock;
    private final MeterRegistry meters;

    public FeedbackAnalyticsQueryBudgetRetentionJob(
            JdbcTemplate jdbc,
            @Value("${app.feedback-analytics.query-budget.retention-days:90}") int retentionDays,
            MeterRegistry meters) {
        this(jdbc, retentionDays, Clock.systemUTC(), meters);
    }

    FeedbackAnalyticsQueryBudgetRetentionJob(JdbcTemplate jdbc, int retentionDays, Clock clock) {
        this(jdbc, retentionDays, clock, new SimpleMeterRegistry());
    }

    FeedbackAnalyticsQueryBudgetRetentionJob(
            JdbcTemplate jdbc, int retentionDays, Clock clock, MeterRegistry meters) {
        if (retentionDays < 7 || retentionDays > 3650) {
            throw new IllegalArgumentException("Query-budget retention must be between 7 and 3650 days");
        }
        this.jdbc = jdbc;
        this.retentionDays = retentionDays;
        this.clock = clock;
        this.meters = meters;
    }

    @Scheduled(cron = "${app.feedback-analytics.query-budget.cleanup-cron:0 20 2 * * *}", zone = "UTC")
    public void cleanupExpiredCounters() {
        LocalDate cutoff = LocalDate.now(clock).minusDays(retentionDays);
        Timer.Sample sample = Timer.start(meters);
        try {
            int deleted = purgeBefore(cutoff);
            meters.counter(METRIC_PREFIX + ".runs", "outcome", "success").increment();
            if (deleted > 0) {
                meters.counter(METRIC_PREFIX + ".deleted.rows").increment(deleted);
            }
            log.info("Feedback analytics query-budget cleanup completed: deletedRows={}, cutoff={}",
                    deleted, cutoff);
        } catch (RuntimeException failure) {
            meters.counter(METRIC_PREFIX + ".runs", "outcome", "failure").increment();
            log.error("Feedback analytics query-budget cleanup failed for cutoff {}", cutoff, failure);
            throw failure;
        } finally {
            sample.stop(meters.timer(METRIC_PREFIX + ".duration"));
        }
    }

    int purgeBefore(LocalDate cutoff) {
        return jdbc.update("""
                DELETE FROM feedback_analytics_query_budget
                WHERE usage_day < ?
                """, cutoff);
    }
}
