package com.amit.aiassistant.privacy;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DataExportService {
    private final JdbcTemplate jdbc;

    public DataExportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public DataExportResponse exportFor(String owner) {
        if (owner == null || owner.isBlank()) {
            throw new IllegalArgumentException("Authenticated owner is required");
        }

        List<ConversationExport> conversations = jdbc.query("""
                SELECT id, title, created_at, updated_at
                FROM conversations
                WHERE owner = ?
                ORDER BY created_at, id
                """, (rs, rowNum) -> new ConversationExport(
                rs.getString("id"),
                rs.getString("title"),
                offset(rs.getTimestamp("created_at")),
                offset(rs.getTimestamp("updated_at")),
                new ArrayList<>()), owner);

        Map<String, List<ConversationExport.ExportedMessage>> messagesByConversation =
                new LinkedHashMap<>();
        conversations.forEach(c -> messagesByConversation.put(c.id(), new ArrayList<>()));

        List<ConversationExport.ExportedMessage> messages = jdbc.query("""
                SELECT m.id, m.conversation_id, m.role, m.content, m.created_at
                FROM chat_messages m
                JOIN conversations c ON c.id = m.conversation_id
                WHERE c.owner = ?
                ORDER BY m.conversation_id, m.id
                """, (rs, rowNum) -> {
            String conversationId = rs.getString("conversation_id");
            return new ConversationExport.ExportedMessage(
                    rs.getLong("id"),
                    rs.getString("role"),
                    rs.getString("content"),
                    offset(rs.getTimestamp("created_at")));
        }, owner);

        // Group by the conversation ID without exposing any other tenant's records.
        Map<Long, String> messageConversation = new LinkedHashMap<>();
        jdbc.query("""
                SELECT m.id, m.conversation_id
                FROM chat_messages m
                JOIN conversations c ON c.id = m.conversation_id
                WHERE c.owner = ?
                ORDER BY m.conversation_id, m.id
                """, rs -> {
            messageConversation.put(rs.getLong("id"), rs.getString("conversation_id"));
        }, owner);

        Map<String, List<ConversationExport.ExportedMessage>> grouped = new LinkedHashMap<>();
        messagesByConversation.keySet().forEach(id -> grouped.put(id, new ArrayList<>()));
        for (ConversationExport.ExportedMessage message : messages) {
            String conversationId = messageConversation.get(message.id());
            if (conversationId != null) {
                grouped.get(conversationId).add(message);
            }
        }

        List<ConversationExport> result = conversations.stream()
                .map(c -> new ConversationExport(c.id(), c.title(), c.createdAt(),
                        c.updatedAt(), grouped.get(c.id())))
                .toList();
        long messageCount = result.stream().mapToLong(c -> c.messages().size()).sum();
        return new DataExportResponse(owner, OffsetDateTime.now(ZoneOffset.UTC),
                result.size(), messageCount, result);
    }

    private static OffsetDateTime offset(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant().atOffset(ZoneOffset.UTC);
    }
}
