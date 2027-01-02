package com.amit.aiassistant.privacy;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LegalHoldReleaseRequest(
        @NotBlank @Size(max = 500) String releaseReason) {
}
