package com.amit.aiassistant.feedback;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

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
}
