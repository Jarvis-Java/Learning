package com.amit.aiassistant.privacy;

import com.amit.aiassistant.service.AuditService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class LegalHoldService {
    private final JdbcTemplate jdbc;
    private final AuditService audit;

    public LegalHoldService(JdbcTemplate jdbc, AuditService audit) {
        this.jdbc = jdbc;
        this.audit = audit;
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.SERIALIZABLE)
    public LegalHoldView place(String conversationId, String reason, String legalReference, String actor) {
        List<String> conversation = jdbc.query("""
                SELECT id FROM conversations WHERE id = ? FOR UPDATE
                """, (rs, row) -> rs.getString(1), conversationId);
        if (conversation.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found");
        }
        List<LegalHoldView> created;
        try {
            created = jdbc.query("""
                    INSERT INTO conversation_legal_holds
                        (id, conversation_id, reason, legal_reference, created_by)
                    VALUES (?, ?, ?, ?, ?)
                    ON CONFLICT (conversation_id) WHERE released_at IS NULL DO NOTHING
                    RETURNING id, conversation_id, reason, legal_reference, created_by,
                              created_at, released_by, released_at, release_reason
                    """, this::map, UUID.randomUUID(), conversationId,
                    reason.trim(), legalReference.trim(), actor);
        } catch (DuplicateKeyException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active legal hold already exists");
        }
        if (created.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An active legal hold already exists");
        }
        audit.record(actor, "LEGAL_HOLD_PLACED", "CONVERSATION", conversationId, "SUCCESS", null);
        return created.get(0);
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.SERIALIZABLE)
    public LegalHoldView release(UUID holdId, String releaseReason, String actor) {
        List<LegalHoldView> released = jdbc.query("""
                UPDATE conversation_legal_holds
                   SET released_at = CURRENT_TIMESTAMP, released_by = ?, release_reason = ?
                 WHERE id = ? AND released_at IS NULL
                RETURNING id, conversation_id, reason, legal_reference, created_by,
                          created_at, released_by, released_at, release_reason
                """, this::map, actor, releaseReason.trim(), holdId);
        if (released.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Active legal hold not found");
        }
        LegalHoldView hold = released.get(0);
        audit.record(actor, "LEGAL_HOLD_RELEASED", "CONVERSATION", hold.conversationId(), "SUCCESS", null);
        return hold;
    }

    public List<LegalHoldView> active(int limit) {
        if (limit < 1 || limit > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and 200");
        }
        return jdbc.query("""
                SELECT id, conversation_id, reason, legal_reference, created_by,
                       created_at, released_by, released_at, release_reason
                  FROM conversation_legal_holds
                 WHERE released_at IS NULL
                 ORDER BY created_at
                 LIMIT ?
                """, this::map, limit);
    }

    private LegalHoldView map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        var releasedAt = rs.getObject("released_at", java.time.OffsetDateTime.class);
        return new LegalHoldView(rs.getObject("id", UUID.class), rs.getString("conversation_id"),
                rs.getString("reason"), rs.getString("legal_reference"), rs.getString("created_by"),
                rs.getObject("created_at", java.time.OffsetDateTime.class),
                rs.getString("released_by"), releasedAt, rs.getString("release_reason"));
    }
}
