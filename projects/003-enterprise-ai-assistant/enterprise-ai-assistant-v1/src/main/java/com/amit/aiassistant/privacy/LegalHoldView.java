package com.amit.aiassistant.privacy;

import java.time.OffsetDateTime;
import java.util.UUID;

public record LegalHoldView(UUID id, String conversationId, String reason,
                            String legalReference, String createdBy,
                            OffsetDateTime createdAt, String releasedBy,
                            OffsetDateTime releasedAt, String releaseReason) {
}
