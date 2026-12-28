package com.amit.aiassistant.feedback;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.server.ResponseStatusException;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class FeedbackAnalyticsQueryBudgetPostgresTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:17.5-alpine")
                    .withDatabaseName("assistant")
                    .withUsername("test")
                    .withPassword("test");

    private JdbcTemplate jdbc;
    private FeedbackAnalyticsQueryBudget budget;

    @BeforeEach
    void setUp() {
        var dataSource = new DriverManagerDataSource(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        dataSource.setDriverClassName("org.postgresql.Driver");
        jdbc = new JdbcTemplate(dataSource);
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS feedback_analytics_query_budget (
                    principal VARCHAR(200) NOT NULL,
                    usage_day DATE NOT NULL,
                    query_count INTEGER NOT NULL DEFAULT 0,
                    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    CONSTRAINT pk_feedback_analytics_query_budget
                        PRIMARY KEY (principal, usage_day),
                    CONSTRAINT ck_feedback_analytics_query_budget_count
                        CHECK (query_count BETWEEN 1 AND 20)
                )
                """);
        jdbc.update("TRUNCATE TABLE feedback_analytics_query_budget");
        budget = new FeedbackAnalyticsQueryBudget(jdbc,
                Clock.fixed(Instant.parse("2026-12-28T00:30:00Z"), ZoneOffset.UTC));
    }

    @Test
    void concurrentRequestsNeverExceedTheDailyLimit() throws Exception {
        int requests = 40;
        try (var executor = Executors.newFixedThreadPool(requests)) {
            var results = executor.invokeAll(java.util.stream.IntStream.range(0, requests)
                    .<java.util.concurrent.Callable<Boolean>>mapToObj(index -> () -> {
                        try {
                            budget.consume("admin@example.test");
                            return true;
                        } catch (ResponseStatusException exhausted) {
                            assertEquals(429, exhausted.getStatusCode().value());
                            return false;
                        }
                    }).toList());

            long accepted = results.stream().filter(result -> {
                try {
                    return result.get();
                } catch (Exception failure) {
                    throw new AssertionError("Concurrent budget request failed unexpectedly", failure);
                }
            }).count();

            assertEquals(20, accepted, "exactly the configured budget must be accepted");
            assertEquals(20, jdbc.queryForObject("""
                    SELECT query_count FROM feedback_analytics_query_budget
                    WHERE principal = ? AND usage_day = DATE '2026-12-28'
                    """, Integer.class, "admin@example.test"));
        }
    }

    @Test
    void budgetIsIsolatedPerPrincipalAndUtcDay() {
        for (int i = 0; i < FeedbackAnalyticsQueryBudget.DAILY_LIMIT; i++) {
            budget.consume("admin-a@example.test");
        }
        assertThrows(ResponseStatusException.class, () -> budget.consume("admin-a@example.test"));

        assertDoesNotThrow(() -> budget.consume("admin-b@example.test"));
        assertEquals(20, jdbc.queryForObject("""
                SELECT query_count FROM feedback_analytics_query_budget
                WHERE principal = 'admin-a@example.test' AND usage_day = DATE '2026-12-28'
                """, Integer.class));
        assertEquals(1, jdbc.queryForObject("""
                SELECT query_count FROM feedback_analytics_query_budget
                WHERE principal = 'admin-b@example.test' AND usage_day = DATE '2026-12-28'
                """, Integer.class));
    }
}
