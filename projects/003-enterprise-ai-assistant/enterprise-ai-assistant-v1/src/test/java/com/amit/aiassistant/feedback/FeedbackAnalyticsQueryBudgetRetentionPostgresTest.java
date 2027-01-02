package com.amit.aiassistant.feedback;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class FeedbackAnalyticsQueryBudgetRetentionPostgresTest {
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

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @BeforeEach
    void createFixture() throws Exception {
        try (Connection connection = connection(); Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE IF EXISTS feedback_analytics_query_budget");
            statement.execute("""
                    CREATE TABLE feedback_analytics_query_budget (
                        principal_key varchar(128) NOT NULL,
                        usage_day date NOT NULL,
                        query_count integer NOT NULL,
                        PRIMARY KEY (principal_key, usage_day)
                    )
                    """);
            try (PreparedStatement insert = connection.prepareStatement("""
                    INSERT INTO feedback_analytics_query_budget(principal_key, usage_day, query_count)
                    VALUES (?, ?, 1)
                    """)) {
                for (int i = 1; i <= 4; i++) {
                    insert.setString(1, "principal-" + i);
                    insert.setObject(2, LocalDate.parse("2026-01-01").plusDays(i));
                    insert.addBatch();
                }
                insert.executeBatch();
            }
        }
    }

    @Test
    void concurrentWorkersClaimDisjointBatchesWithoutWaitingForEachOther() throws Exception {
        CountDownLatch firstWorkerHasLocks = new CountDownLatch(1);
        CountDownLatch releaseFirstWorker = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = workers.submit(() -> {
                try (Connection connection = connection()) {
                    connection.setAutoCommit(false);
                    int deleted = deleteBatch(connection);
                    firstWorkerHasLocks.countDown();
                    if (!releaseFirstWorker.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting to release first worker");
                    }
                    connection.commit();
                    return deleted;
                }
            });

            assertTrue(firstWorkerHasLocks.await(5, TimeUnit.SECONDS), "first worker did not acquire its batch");
            Future<Integer> second = workers.submit(() -> {
                try (Connection connection = connection()) {
                    connection.setAutoCommit(false);
                    int deleted = deleteBatch(connection);
                    connection.commit();
                    return deleted;
                }
            });

            int secondDeleted = second.get(5, TimeUnit.SECONDS);
            releaseFirstWorker.countDown();
            int firstDeleted = first.get(5, TimeUnit.SECONDS);

            assertEquals(2, firstDeleted);
            assertEquals(2, secondDeleted);
            assertEquals(0, countRemainingRows());
        } finally {
            releaseFirstWorker.countDown();
            workers.shutdownNow();
        }
    }

    private int deleteBatch(Connection connection) throws Exception {
        try (PreparedStatement statement = connection.prepareStatement(DELETE_BATCH_SQL)) {
            statement.setObject(1, LocalDate.parse("2026-02-01"));
            statement.setInt(2, 2);
            return statement.executeUpdate();
        }
    }

    private int countRemainingRows() throws Exception {
        try (Connection connection = connection();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery("SELECT count(*) FROM feedback_analytics_query_budget")) {
            result.next();
            return result.getInt(1);
        }
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }
}
