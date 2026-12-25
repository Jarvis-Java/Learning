package com.amit.aiassistant.feedback;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;

@Service
public class FeedbackService {
    private final JdbcTemplate jdbc;

    public FeedbackService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Feedback is accepted only for an assistant message belonging to the
     * authenticated principal. A unique message key makes retries idempotent.
     */
    public boolean submit(String owner, String conversationId, long messageId, FeedbackRequest request) {
        int changed = jdbc.update("""
                INSERT INTO assistant_feedback(message_id, conversation_id, owner, rating, category, comment)
                SELECT m.id, c.id, c.owner, ?, ?, ?
                FROM chat_messages m
                JOIN conversations c ON c.id = m.conversation_id
                WHERE m.id = ? AND c.id = ? AND c.owner = ? AND m.role = 'ASSISTANT'
                ON CONFLICT (message_id) DO UPDATE SET
                    rating = EXCLUDED.rating,
                    category = EXCLUDED.category,
                    comment = EXCLUDED.comment,
                    updated_at = CURRENT_TIMESTAMP
                WHERE assistant_feedback.owner = EXCLUDED.owner
                """, request.rating(), request.normalizedCategory(), request.comment(),
                messageId, conversationId, owner);
        return changed == 1;
    }

    public List<FeedbackReceipt> listForConversation(String owner, String conversationId) {
        return jdbc.query("""
                SELECT f.message_id, f.rating, f.category, f.comment, f.updated_at
                FROM assistant_feedback f
                JOIN conversations c ON c.id = f.conversation_id
                WHERE f.owner = ? AND f.conversation_id = ? AND c.owner = ?
                ORDER BY f.updated_at DESC
                """, (rs, row) -> mapReceipt(rs), owner, conversationId, owner);
    }

    public FeedbackSummary summary(String owner) {
        return jdbc.queryForObject("""
                SELECT COUNT(*) AS total_responses,
                       COALESCE(AVG(rating), 0) AS average_rating,
                       COUNT(*) FILTER (WHERE rating >= 4) AS positive_responses,
                       COUNT(*) FILTER (WHERE rating <= 2) AS negative_responses
                FROM assistant_feedback
                WHERE owner = ?
                """, (rs, row) -> new FeedbackSummary(
                rs.getLong("total_responses"), rs.getDouble("average_rating"),
                rs.getLong("positive_responses"), rs.getLong("negative_responses")), owner);
    }

    private FeedbackReceipt mapReceipt(ResultSet rs) throws SQLException {
        OffsetDateTime updated = rs.getObject("updated_at", OffsetDateTime.class);
        return new FeedbackReceipt(rs.getLong("message_id"), rs.getInt("rating"),
                rs.getString("category"), rs.getString("comment"), updated);
    }
}
