package com.amit.aiassistant.privacy;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.junit.jupiter.api.Assertions.*;

class RetentionPreviewTest {
    @Test
    void exposesHeldCountSeparatelyFromPurgeEligibleCount() {
        RetentionPreview preview = new RetentionPreview(180,
                OffsetDateTime.parse("2026-06-29T00:00:00Z"), 7, 28, 2);
        assertEquals(7, preview.conversationsEligible());
        assertEquals(2, preview.conversationsProtectedByLegalHold());
    }
}
