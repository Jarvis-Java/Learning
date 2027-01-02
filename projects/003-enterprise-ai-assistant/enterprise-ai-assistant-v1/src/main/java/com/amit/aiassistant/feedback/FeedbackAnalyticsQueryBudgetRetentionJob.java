package com.amit.aiassistant.feedback;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/** Removes expired analytics counters in bounded database statements. */
@Component
public class FeedbackAnalyticsQueryBudgetRetentionJob {
    private static final Logger log = LoggerFactory.getLogger(FeedbackAnalyticsQueryBudgetRetentionJob.class);
    private static final String METRIC_PREFIX = "feedback.analytics.query_budget.cleanup";
    private static final String DELETE_BATCH_SQL = """
            WITH delete_batch AS (
                SELECT ctid
                FROM feedback_analytics_query_budget
                WHERE usage_day < ?
                ORDER BY usage_day
                LIMIT ?
                FOR UPDATE SKIP LOCKED
            )
            DELETE FROM feedback_analytics_query_budget AS expired
            USING delete_batch
            WHERE expired.ctid = delete_batch.ctid
            """;

    private final JdbcTemplate jdbc;
    private final int retentionDays;
    private final int batchSize;
    private final int maxBatchesPerRun;
    private final Clock clock;
    private final MeterRegistry meters;

    public FeedbackAnalyticsQueryBudgetRetentionJob(
            JdbcTemplate jdbc,
            @Value("${app.feedback-analytics.query-budget.retention-days:90}") int retentionDays,
            @Value("${app.feedback-analytics.query-budget.batch-size:500}") int batchSize,
            @Value("${app.feedback-analytics.query-budget.max-batches-per-run:20}") int maxBatchesPerRun,
            MeterRegistry meters) {
        this(jdbc, retentionDays, batchSize, maxBatchesPerRun, Clock.systemUTC(), meters);
    }

    FeedbackAnalyticsQueryBudgetRetentionJob(
            JdbcTemplate jdbc, int retentionDays, Clock clock, MeterRegistry meters) {
        this(jdbc, retentionDays, 500, 20, clock, meters);
    }

    FeedbackAnalyticsQueryBudgetRetentionJob(
            JdbcTemplate jdbc, int retentionDays, int batchSize, int maxBatchesPerRun,
            Clock clock, MeterRegistry meters) {
        if (retentionDays < 7 || retentionDays > 3650) {
            throw new IllegalArgumentException("Query-budget retention must be between 7 and 3650 days");
        }
        if (batchSize < 1 || batchSize > 10_000) {
            throw new IllegalArgumentException("Query-budget cleanup batch size must be between 1 and 10000");
        }
        if (maxBatchesPerRun < 1 || maxBatchesPerRun > 1000) {
            throw new IllegalArgumentException("Query-budget cleanup max batches must be between 1 and 1000");
        }
        this.jdbc = jdbc;
        this.retentionDays = retentionDays;
        this.batchSize = batchSize;
        this.maxBatchesPerRun = maxBatchesPerRun;
        this.clock = clock;
        this.meters = meters;
    }

    @Scheduled(cron = "${app.feedback-analytics.query-budget.cleanup-cron:0 20 2 * * *}", zone = "UTC")
    public void cleanupExpiredCounters() {
        LocalDate cutoff = LocalDate.now(clock).minusDays(retentionDays);
        Timer.Sample sample = Timer.start(meters);
        try {
            CleanupResult result = purgeBefore(cutoff);
            meters.counter(METRIC_PREFIX + ".runs", "outcome", "success").increment();
            meters.counter(METRIC_PREFIX + ".batches").increment(result.batches());
            if (result.deletedRows() > 0) {
                meters.counter(METRIC_PREFIX + ".deleted.rows").increment(result.deletedRows());
            }
            if (result.limitReached()) {
                meters.counter(METRIC_PREFIX + ".limited").increment();
                log.warn("Feedback analytics query-budget cleanup reached its batch limit: deletedRows={}, batches={}, cutoff={}",
                        result.deletedRows(), result.batches(), cutoff);
            } else {
                log.info("Feedback analytics query-budget cleanup completed: deletedRows={}, batches={}, cutoff={}",
                        result.deletedRows(), result.batches(), cutoff);
            }
        } catch (RuntimeException failure) {
            meters.counter(METRIC_PREFIX + ".runs", "outcome", "failure").increment();
            log.error("Feedback analytics query-budget cleanup failed for cutoff {}", cutoff, failure);
            throw failure;
        } finally {
            sample.stop(meters.timer(METRIC_PREFIX + ".duration"));
        }
    }

    CleanupResult purgeBefore(LocalDate cutoff) {
        int deletedRows = 0;
        int batches = 0;
        for (; batches < maxBatchesPerRun; batches++) {
            int deleted = jdbc.update(DELETE_BATCH_SQL, cutoff, batchSize);
            deletedRows += deleted;
            if (deleted < batchSize) {
                return new CleanupResult(deletedRows, batches + 1, false);
            }
        }
        return new CleanupResult(deletedRows, batches, true);
    }

    record CleanupResult(int deletedRows, int batches, boolean limitReached) { }
}
