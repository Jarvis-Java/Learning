package com.amit.aiassistant.feedback;

import java.time.LocalDate;

/** Aggregate-only Monday-anchored UTC weekly quality signal. */
public record FeedbackAnalyticsWeek(
        LocalDate weekStarting,
        long responses,
        double averageRating,
        long positiveResponses,
        long negativeResponses,
        double positiveRate) { }
