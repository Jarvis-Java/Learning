package com.amit.aiassistant.knowledge;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KnowledgeReviewDecisionRequest(
        @NotNull Decision decision,
        @NotBlank @Size(max = 500) String reason) {
    public enum Decision { APPROVE, REJECT }
}
