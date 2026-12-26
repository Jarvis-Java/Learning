package com.amit.aiassistant.privacy;

import com.amit.aiassistant.service.AuditService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

@Service
public class RetentionGovernanceService {
    private final JdbcTemplate jdbc;
    private final AuditService audit;
    private final int retentionDays;

    public RetentionGovernanceService(JdbcTemplate jdbc, AuditService audit,
            @Value("${app.retention.conversation-days:180}") int retentionDays) {
        if (retentionDays < 30 || retentionDays > 3650) {
            throw new IllegalArgumentException("Conversation retention must be between 30 and 3650 days");
        }
        this.jdbc = jdbc;
        this.audit = audit;
        this.retentionDays = retentionDays;
    }

    public RetentionPreview preview() {
        OffsetDateTime cutoff = cutoff();
        long conversations = count("""
                SELECT COUNT(*) FROM conversations c
                 WHERE c.updated_at < ?
                   AND NOT EXISTS (
                       SELECT 1 FROM conversation_legal_holds h
                        WHERE h.conversation_id = c.id AND h.released_at IS NULL
                   )
                """, cutoff);
        long messages = count("""
                SELECT COUNT(*) FROM chat_messages m
                JOIN conversations c ON c.id = m.conversation_id
                WHERE c.updated_at < ?
                  AND NOT EXISTS (
                      SELECT 1 FROM conversation_legal_holds h
                       WHERE h.conversation_id = c.id AND h.released_at IS NULL
                  )
                """, cutoff);
        long held = count("""
                SELECT COUNT(*) FROM conversations c
                 WHERE c.updated_at < ?
                   AND EXISTS (
                       SELECT 1 FROM conversation_legal_holds h
                        WHERE h.conversation_id = c.id AND h.released_at IS NULL
                   )
                """, cutoff);
        return new RetentionPreview(retentionDays, cutoff, conversations, messages, held);
    }

    @Transactional
    public RetentionPurgeResult purge(String administrator) {
        OffsetDateTime cutoff = cutoff();
        long messages = count("""
                SELECT COUNT(*) FROM chat_messages m
                JOIN conversations c ON c.id = m.conversation_id
                WHERE c.updated_at < ?
                  AND NOT EXISTS (
                      SELECT 1 FROM conversation_legal_holds h
                       WHERE h.conversation_id = c.id AND h.released_at IS NULL
                  )
                """, cutoff);
        long conversations = jdbc.update("""
                DELETE FROM conversations c
                 WHERE c.updated_at < ?
                   AND NOT EXISTS (
                       SELECT 1 FROM conversation_legal_holds h
                        WHERE h.conversation_id = c.id AND h.released_at IS NULL
                   )
                """, cutoff);
        audit.record(administrator, "RETENTION_PURGE", "CONVERSATION", "expired",
                "SUCCESS", null);
        long held = count("""
                SELECT COUNT(*) FROM conversation_legal_holds
                 WHERE released_at IS NULL
                """);
        return new RetentionPurgeResult(OffsetDateTime.now(ZoneOffset.UTC),
                retentionDays, conversations, messages, held);
    }

    private long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0L : value;
    }

    private OffsetDateTime cutoff() {
        return OffsetDateTime.now(ZoneOffset.UTC).minusDays(retentionDays);
    }
}
