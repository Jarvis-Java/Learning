package com.amit.aiassistant.knowledge;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record KnowledgeSubmissionRequest(
        @NotBlank @Size(max = 200) String source,
        @NotBlank @Size(max = 1_000_000) String text) {
}
