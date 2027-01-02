package com.amit.aiassistant.feedback;

import java.time.LocalDate;

/** Aggregate-only daily quality signal; contains no principal, prompt or response text. */
public record FeedbackAnalyticsDay(
        LocalDate day,
        long responses,
        double averageRating,
        long positiveResponses,
        long negativeResponses,
        double positiveRate) { }
