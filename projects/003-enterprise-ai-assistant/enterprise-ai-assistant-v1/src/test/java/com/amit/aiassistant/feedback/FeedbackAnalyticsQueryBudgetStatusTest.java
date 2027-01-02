package com.amit.aiassistant.feedback;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FeedbackAnalyticsQueryBudgetStatusTest {
    private static final Clock UTC = Clock.fixed(
            Instant.parse("2026-12-28T17:00:00Z"), ZoneOffset.UTC);

    @Test
    void reportsFullAllowanceWhenNoCounterExists() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(contains("SELECT query_count"), any(org.springframework.jdbc.core.RowMapper.class),
                eq("admin"), eq(java.time.LocalDate.parse("2026-12-28")))).thenReturn(List.of());

        var status = new FeedbackAnalyticsQueryBudget(jdbc, UTC).status("admin");

        assertEquals(20, status.dailyLimit());
        assertEquals(0, status.used());
        assertEquals(20, status.remaining());
        assertEquals(Instant.parse("2026-12-29T00:00:00Z"), status.resetsAt().toInstant());
    }

    @Test
    void reportsRemainingAllowanceWithoutConsumingIt() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(contains("SELECT query_count"), any(org.springframework.jdbc.core.RowMapper.class),
                eq("admin"), eq(java.time.LocalDate.parse("2026-12-28")))).thenReturn(List.of(7));

        var status = new FeedbackAnalyticsQueryBudget(jdbc, UTC).status("admin");

        assertEquals(7, status.used());
        assertEquals(13, status.remaining());
        verify(jdbc, times(1)).query(contains("SELECT query_count"),
                any(org.springframework.jdbc.core.RowMapper.class), eq("admin"),
                eq(java.time.LocalDate.parse("2026-12-28")));
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test
    void clampsRemainingAtZeroForDefensiveHandling() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.query(contains("SELECT query_count"), any(org.springframework.jdbc.core.RowMapper.class),
                eq("admin"), any(java.time.LocalDate.class))).thenReturn(List.of(25));

        var status = new FeedbackAnalyticsQueryBudget(jdbc, UTC).status("admin");

        assertEquals(0, status.remaining());
    }

    @Test
    void rejectsInvalidPrincipalWithoutDatabaseAccess() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        assertThrows(IllegalArgumentException.class,
                () -> new FeedbackAnalyticsQueryBudget(jdbc, UTC).status(" "));
        verifyNoInteractions(jdbc);
    }
}
