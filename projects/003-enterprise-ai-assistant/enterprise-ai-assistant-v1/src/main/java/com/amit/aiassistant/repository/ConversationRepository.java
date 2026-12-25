package com.amit.aiassistant.repository;

import com.amit.aiassistant.dto.ConversationSummary;
import com.amit.aiassistant.dto.MessageView;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ConversationRepository {
    private final JdbcTemplate jdbc;
    public ConversationRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public String create(String owner, String title) {
        String id = UUID.randomUUID().toString();
        jdbc.update("INSERT INTO conversations(id, owner, title) VALUES (?, ?, ?)", id, owner, title);
        return id;
    }
    public boolean belongsTo(String id, String owner) {
        return Boolean.TRUE.equals(jdbc.query("SELECT EXISTS(SELECT 1 FROM conversations WHERE id=? AND owner=?)",
                rs -> rs.next() && rs.getBoolean(1), id, owner));
    }
    public void append(String id, String role, String content) {
        jdbc.update("INSERT INTO chat_messages(conversation_id, role, content) VALUES (?, ?, ?)", id, role, content);
        jdbc.update("UPDATE conversations SET updated_at=CURRENT_TIMESTAMP WHERE id=?", id);
    }
    public List<MessageView> recentMessages(String id, int limit) {
        return jdbc.query("SELECT id, role, content, created_at FROM (SELECT id, role, content, created_at FROM chat_messages WHERE conversation_id=? ORDER BY id DESC LIMIT ?) m ORDER BY id",
                (rs, n) -> new MessageView(rs.getLong("id"), rs.getString("role"), rs.getString("content"), rs.getTimestamp("created_at").toInstant()), id, limit);
    }
    public List<MessageView> allMessages(String id) {
        return jdbc.query("SELECT id, role, content, created_at FROM chat_messages WHERE conversation_id=? ORDER BY id",
                (rs, n) -> new MessageView(rs.getLong("id"), rs.getString("role"), rs.getString("content"), rs.getTimestamp("created_at").toInstant()), id);
    }
    public List<ConversationSummary> list(String owner) {
        return jdbc.query("SELECT id,title,created_at,updated_at FROM conversations WHERE owner=? ORDER BY updated_at DESC",
                (rs,n) -> new ConversationSummary(rs.getString("id"),rs.getString("title"),rs.getTimestamp("created_at").toInstant(),rs.getTimestamp("updated_at").toInstant()), owner);
    }
    public Optional<String> findOwner(String id) {
        return jdbc.query("SELECT owner FROM conversations WHERE id=?", rs -> rs.next()?Optional.of(rs.getString(1)):Optional.empty(), id);
    }
    public void delete(String id, String owner) { jdbc.update("DELETE FROM conversations WHERE id=? AND owner=?", id, owner); }
}
