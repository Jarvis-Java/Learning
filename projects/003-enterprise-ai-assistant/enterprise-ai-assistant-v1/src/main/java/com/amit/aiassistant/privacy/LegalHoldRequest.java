package com.amit.aiassistant.privacy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LegalHoldRequest(
        @NotBlank @Size(max = 120) String conversationId,
        @NotBlank @Size(max = 500) String reason,
        @NotBlank @Size(max = 160) String legalReference) {
}
