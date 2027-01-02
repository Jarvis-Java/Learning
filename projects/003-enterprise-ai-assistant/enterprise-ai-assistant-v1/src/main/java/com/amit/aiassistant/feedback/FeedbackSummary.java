package com.amit.aiassistant.feedback;

public record FeedbackSummary(long totalResponses, double averageRating,
                              long positiveResponses, long negativeResponses) {}
