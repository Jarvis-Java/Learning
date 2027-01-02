package com.amit.aiassistant.feedback;

import java.time.OffsetDateTime;

public record FeedbackReceipt(long messageId, int rating, String category,
                              String comment, OffsetDateTime submittedAt) {}
