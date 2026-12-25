package com.amit.aiassistant.feedback;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FeedbackRequest(
        @NotNull @Min(1) @Max(5) Integer rating,
        @Size(max = 40) String category,
        @Size(max = 1000) String comment
) {
    public String normalizedCategory() {
        return category == null || category.isBlank() ? "GENERAL" : category.trim().toUpperCase();
    }
}
