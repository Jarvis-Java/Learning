package com.amit.aiassistant.knowledge;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class KnowledgeReviewCursorTest {
    @Test
    void roundTripsTimestampAndDocumentId() {
        var expected = new KnowledgeReviewCursor(
                OffsetDateTime.parse("2027-01-02T10:15:30.123456Z"),
                UUID.fromString("e5a8a6ad-1c11-4f45-8b16-29e9e6a0c333"));

        assertEquals(expected, KnowledgeReviewCursor.decode(expected.encode()));
    }

    @Test
    void rejectsMalformedAndOversizedTokens() {
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> KnowledgeReviewCursor.decode("not-a-cursor"));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> KnowledgeReviewCursor.decode("x".repeat(257)));
    }
}
