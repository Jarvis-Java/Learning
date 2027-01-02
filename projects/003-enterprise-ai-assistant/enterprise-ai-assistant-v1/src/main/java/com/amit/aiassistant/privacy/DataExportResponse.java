package com.amit.aiassistant.privacy;

import java.time.OffsetDateTime;
import java.util.List;

public record DataExportResponse(
        String owner,
        OffsetDateTime exportedAt,
        int conversationCount,
        long messageCount,
        List<ConversationExport> conversations) {
    public DataExportResponse {
        conversations = List.copyOf(conversations);
    }
}
