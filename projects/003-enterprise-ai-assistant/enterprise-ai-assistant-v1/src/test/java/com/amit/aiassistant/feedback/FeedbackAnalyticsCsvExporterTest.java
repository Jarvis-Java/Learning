package com.amit.aiassistant.feedback;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FeedbackAnalyticsCsvExporterTest {
    @Test
    void exportsDailyAggregateWithStableLocaleIndependentDecimals() {
        var row = new FeedbackAnalyticsDay(LocalDate.parse("2026-12-01"),
                10, 4.25, 6, 1, 0.6);

        String csv = new String(FeedbackAnalyticsCsvExporter.daily(List.of(row)),
                StandardCharsets.UTF_8);

        assertEquals("""
                period_start,responses,average_rating,positive_responses,negative_responses,positive_rate
                2026-12-01,10,4.2500,6,1,0.6000
                """, csv);
    }

    @Test
    void exportsWeeklyAggregateAndHeaderForEmptyResult() {
        var row = new FeedbackAnalyticsWeek(LocalDate.parse("2026-11-30"),
                8, 3.75, 4, 2, 0.5);

        assertEquals("""
                period_start,responses,average_rating,positive_responses,negative_responses,positive_rate
                2026-11-30,8,3.7500,4,2,0.5000
                """, new String(FeedbackAnalyticsCsvExporter.weekly(List.of(row)),
                StandardCharsets.UTF_8));
        assertEquals("period_start,responses,average_rating,positive_responses,negative_responses,positive_rate\n",
                new String(FeedbackAnalyticsCsvExporter.daily(List.of()), StandardCharsets.UTF_8));
    }
}
