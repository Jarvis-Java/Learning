package com.amit.aiassistant.feedback;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/**
 * Serializes aggregate-only analytics to a deterministic UTF-8 CSV document.
 * No user-controlled text is accepted by this exporter.
 */
public final class FeedbackAnalyticsCsvExporter {
    private static final String HEADER =
            "period_start,responses,average_rating,positive_responses,negative_responses,positive_rate\n";

    private FeedbackAnalyticsCsvExporter() { }

    public static byte[] daily(List<FeedbackAnalyticsDay> rows) {
        StringBuilder csv = new StringBuilder(HEADER);
        for (FeedbackAnalyticsDay row : rows) {
            csv.append(row.day()).append(',')
                    .append(row.responses()).append(',')
                    .append(decimal(row.averageRating())).append(',')
                    .append(row.positiveResponses()).append(',')
                    .append(row.negativeResponses()).append(',')
                    .append(decimal(row.positiveRate())).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    public static byte[] weekly(List<FeedbackAnalyticsWeek> rows) {
        StringBuilder csv = new StringBuilder(HEADER);
        for (FeedbackAnalyticsWeek row : rows) {
            csv.append(row.weekStarting()).append(',')
                    .append(row.responses()).append(',')
                    .append(decimal(row.averageRating())).append(',')
                    .append(row.positiveResponses()).append(',')
                    .append(row.negativeResponses()).append(',')
                    .append(decimal(row.positiveRate())).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String decimal(double value) {
        return String.format(Locale.ROOT, "%.4f", value);
    }
}
