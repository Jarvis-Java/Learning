package com.amit.aiassistant.privacy;

import java.time.OffsetDateTime;

public record RetentionPurgeResult(
        OffsetDateTime executedAt,
        int retentionDays,
        long conversationsDeleted,
        long messagesDeleted,
        long activeLegalHolds) {
}
