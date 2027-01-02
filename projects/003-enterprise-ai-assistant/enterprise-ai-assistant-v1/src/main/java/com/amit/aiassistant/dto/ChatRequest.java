package com.amit.aiassistant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        String conversationId,
        @NotBlank @Size(max = 8000) String message,
        boolean useKnowledgeBase,
        boolean enableTools) { }
