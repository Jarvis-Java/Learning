package com.amit.aiassistant.privacy;

import jakarta.validation.constraints.NotBlank;

public record RetentionPurgeRequest(@NotBlank String confirmation) {
    public static final String REQUIRED_CONFIRMATION = "PURGE_EXPIRED_CONVERSATIONS";
}
