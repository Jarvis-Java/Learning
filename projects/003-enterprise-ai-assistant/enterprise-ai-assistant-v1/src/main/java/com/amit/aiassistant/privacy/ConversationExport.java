package com.amit.aiassistant.privacy;

import java.time.OffsetDateTime;
import java.util.List;

public record ConversationExport(
        String id,
        String title,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<ExportedMessage> messages) {
    public ConversationExport {
        messages = List.copyOf(messages);
    }

    public record ExportedMessage(
            long id,
            String role,
            String content,
            OffsetDateTime createdAt) {
    }
}
