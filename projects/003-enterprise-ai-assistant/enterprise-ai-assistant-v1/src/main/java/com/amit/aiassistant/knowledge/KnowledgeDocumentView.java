package com.amit.aiassistant.knowledge;

import java.time.OffsetDateTime;
import java.util.UUID;

public record KnowledgeDocumentView(
        UUID id, String owner, String source, String contentType, String contentSha256,
        KnowledgeDocumentStatus status, String submittedBy, OffsetDateTime submittedAt,
        String reviewedBy, OffsetDateTime reviewedAt, String reviewReason,
        OffsetDateTime publishedAt, int chunkCount, int version) {
}
