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
        long conversations = jdbc.queryForObject("""
                SELECT COUNT(*) FROM conversations WHERE updated_at < ?
                """, Long.class, cutoff);
        long messages = jdbc.queryForObject("""
                SELECT COUNT(*) FROM chat_messages m
                JOIN conversations c ON c.id = m.conversation_id
                WHERE c.updated_at < ?
                """, Long.class, cutoff);
        return new RetentionPreview(retentionDays, cutoff, conversations, messages);
    }

    @Transactional
    public RetentionPurgeResult purge(String administrator) {
        OffsetDateTime cutoff = cutoff();
        long messages = jdbc.queryForObject("""
                SELECT COUNT(*) FROM chat_messages m
                JOIN conversations c ON c.id = m.conversation_id
                WHERE c.updated_at < ?
                """, Long.class, cutoff);
        long conversations = jdbc.queryForObject("""
                SELECT COUNT(*) FROM conversations WHERE updated_at < ?
                """, Long.class, cutoff);
        jdbc.update("DELETE FROM conversations WHERE updated_at < ?", cutoff);
        audit.record(administrator, "RETENTION_PURGE", "CONVERSATION", "expired",
                "SUCCESS", null);
        return new RetentionPurgeResult(OffsetDateTime.now(ZoneOffset.UTC),
                retentionDays, conversations, messages);
    }

    private OffsetDateTime cutoff() {
        return OffsetDateTime.now(ZoneOffset.UTC).minusDays(retentionDays);
    }
}
