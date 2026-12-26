package com.amit.aiassistant.privacy;

import java.time.OffsetDateTime;

public record RetentionPreview(
        int retentionDays,
        OffsetDateTime cutoff,
        long conversationsEligible,
        long messagesEligible,
        long conversationsProtectedByLegalHold) {
}
