package com.amit.aiassistant.feedback;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Safe, principal-scoped view of the caller's daily analytics allowance. */
public record FeedbackAnalyticsQueryBudgetStatus(
        LocalDate usageDay,
        int dailyLimit,
        int used,
        int remaining,
        OffsetDateTime resetsAt) {
}
