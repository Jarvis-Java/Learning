package com.amit.aiassistant.knowledge;

import com.amit.aiassistant.service.AuditService;
import com.amit.aiassistant.service.KnowledgeService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class KnowledgeGovernanceService {
    private static final int MAX_CONTENT_CHARS = 1_000_000;
    private final JdbcTemplate jdbc;
    private final KnowledgeService knowledge;
    private final AuditService audit;

    public KnowledgeGovernanceService(JdbcTemplate jdbc, KnowledgeService knowledge, AuditService audit) {
        this.jdbc = jdbc;
        this.knowledge = knowledge;
        this.audit = audit;
    }

    @Transactional
    public KnowledgeDocumentView submit(String owner, String source, String content, String contentType) {
        require(owner, "Authenticated owner is required");
        require(source, "Document source is required");
        require(content, "Document content is required");
        if (source.length() > 200 || content.length() > MAX_CONTENT_CHARS) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Document exceeds governance limits");
        }
        if (!List.of("text/plain", "application/pdf").contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Unsupported document content type");
        }
        UUID id = UUID.randomUUID();
        try {
            jdbc.update("""
                    INSERT INTO knowledge_documents
                        (id, owner, source, content_type, content_text, content_sha256,
                         status, submitted_by, version)
                    VALUES (?, ?, ?, ?, ?, ?, 'SUBMITTED', ?, 1)
                    """, id, owner, source.strip(), contentType, content, sha256(content), owner);
        } catch (DuplicateKeyException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An identical document was already submitted by this owner");
        }
        audit.record(owner, "KNOWLEDGE_DOCUMENT_SUBMITTED", "KNOWLEDGE_DOCUMENT", id.toString(), "SUCCESS", null);
        return byId(id);
    }

    public List<KnowledgeDocumentView> mine(String owner, int limit) {
        requireLimit(limit);
        return jdbc.query("""
                SELECT id, owner, source, content_type, content_sha256, status, submitted_by,
                       submitted_at, reviewed_by, reviewed_at, review_reason, published_at,
                       chunk_count, version
                  FROM knowledge_documents WHERE owner = ?
                 ORDER BY submitted_at DESC, id DESC LIMIT ?
                """, this::map, owner, limit);
    }

    /**
     * Returns a bounded keyset page. The (submitted_at, id) tuple is unique and
     * stable for ordering; rows that leave SUBMITTED state naturally leave the queue.
     */
    public KnowledgeReviewQueuePage reviewQueuePage(String cursorToken, int limit) {
        if (limit < 1 || limit > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and 100");
        }
        KnowledgeReviewCursor cursor = cursorToken == null || cursorToken.isBlank()
                ? null : KnowledgeReviewCursor.decode(cursorToken);
        List<KnowledgeDocumentView> rows;
        if (cursor == null) {
            rows = jdbc.query("""
                    SELECT id, owner, source, content_type, content_sha256, status, submitted_by,
                           submitted_at, reviewed_by, reviewed_at, review_reason, published_at,
                           chunk_count, version
                      FROM knowledge_documents
                     WHERE status = 'SUBMITTED'
                     ORDER BY submitted_at DESC, id DESC
                     LIMIT ?
                    """, this::map, limit + 1);
        } else {
            rows = jdbc.query("""
                    SELECT id, owner, source, content_type, content_sha256, status, submitted_by,
                           submitted_at, reviewed_by, reviewed_at, review_reason, published_at,
                           chunk_count, version
                      FROM knowledge_documents
                     WHERE status = 'SUBMITTED'
                       AND (submitted_at < ? OR (submitted_at = ? AND id < ?))
                     ORDER BY submitted_at DESC, id DESC
                     LIMIT ?
                    """, this::map, cursor.submittedAt(), cursor.submittedAt(), cursor.id(), limit + 1);
        }
        boolean hasMore = rows.size() > limit;
        List<KnowledgeDocumentView> items = hasMore
                ? List.copyOf(rows.subList(0, limit)) : List.copyOf(rows);
        String nextCursor = hasMore
                ? new KnowledgeReviewCursor(items.get(items.size() - 1).submittedAt(),
                    items.get(items.size() - 1).id()).encode()
                : null;
        return new KnowledgeReviewQueuePage(items, nextCursor);
    }

    public List<KnowledgeDocumentView> reviewQueue(int limit) {
        requireLimit(limit);
        return jdbc.query("""
                SELECT id, owner, source, content_type, content_sha256, status, submitted_by,
                       submitted_at, reviewed_by, reviewed_at, review_reason, published_at,
                       chunk_count, version
                  FROM knowledge_documents WHERE status = 'SUBMITTED'
                 ORDER BY submitted_at, id LIMIT ?
                """, this::map, limit);
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public KnowledgeDocumentView decide(UUID id, KnowledgeReviewDecisionRequest.Decision decision,
                                         String reason, String reviewer) {
        var rows = jdbc.query("""
                SELECT id, owner, source, content_type, content_sha256, status, submitted_by,
                       submitted_at, reviewed_by, reviewed_at, review_reason, published_at,
                       chunk_count, version
                  FROM knowledge_documents WHERE id = ? FOR UPDATE
                """, this::map, id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
        KnowledgeDocumentView current = rows.get(0);
        if (current.submittedBy().equals(reviewer)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Submitter cannot review their own document");
        }
        KnowledgeDocumentStatus target = decision == KnowledgeReviewDecisionRequest.Decision.APPROVE
                ? KnowledgeDocumentStatus.APPROVED : KnowledgeDocumentStatus.REJECTED;
        if (!current.status().canTransitionTo(target)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Document is no longer awaiting review");
        }
        jdbc.update("""
                UPDATE knowledge_documents
                   SET status = ?, reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP,
                       review_reason = ?, version = version + 1
                 WHERE id = ? AND status = 'SUBMITTED'
                """, target.name(), reviewer, reason.strip(), id);
        audit.record(reviewer, "KNOWLEDGE_DOCUMENT_" + target.name(), "KNOWLEDGE_DOCUMENT",
                id.toString(), "SUCCESS", null);
        return byId(id);
    }

    /**
     * Approval commits before vector publication. A failed vector write leaves the
     * row APPROVED and retryable through the admin publication endpoint.
     */
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public KnowledgeDocumentView publish(UUID id, String actor) {
        var rows = jdbc.query("""
                SELECT id, owner, source, content_type, content_text, content_sha256, status
                  FROM knowledge_documents WHERE id = ? FOR UPDATE
                """, (rs, row) -> new StagedDocument(
                rs.getObject("id", UUID.class), rs.getString("owner"), rs.getString("source"),
                rs.getString("content_type"), rs.getString("content_text"),
                rs.getString("content_sha256"), KnowledgeDocumentStatus.valueOf(rs.getString("status"))), id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
        StagedDocument doc = rows.get(0);
        if (doc.status() == KnowledgeDocumentStatus.PUBLISHED) return byId(id);
        if (doc.status() != KnowledgeDocumentStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only approved documents can be published");
        }
        if (!sha256(doc.content()).equals(doc.digest())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Staged document integrity check failed; publication was blocked");
        }
        int chunks = knowledge.ingestApproved(doc.owner(), doc.source(), doc.content(),
                doc.contentType(), doc.digest(), id.toString());
        jdbc.update("""
                UPDATE knowledge_documents
                   SET status = 'PUBLISHED', published_at = CURRENT_TIMESTAMP,
                       chunk_count = ?, version = version + 1
                 WHERE id = ? AND status = 'APPROVED'
                """, chunks, id);
        audit.record(actor, "KNOWLEDGE_DOCUMENT_PUBLISHED", "KNOWLEDGE_DOCUMENT",
                id.toString(), "SUCCESS", null);
        return byId(id);
    }

    private KnowledgeDocumentView byId(UUID id) {
        var rows = jdbc.query("""
                SELECT id, owner, source, content_type, content_sha256, status, submitted_by,
                       submitted_at, reviewed_by, reviewed_at, review_reason, published_at,
                       chunk_count, version FROM knowledge_documents WHERE id = ?
                """, this::map, id);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found");
        return rows.get(0);
    }

    private KnowledgeDocumentView map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new KnowledgeDocumentView(rs.getObject("id", UUID.class), rs.getString("owner"),
                rs.getString("source"), rs.getString("content_type"), rs.getString("content_sha256"),
                KnowledgeDocumentStatus.valueOf(rs.getString("status")), rs.getString("submitted_by"),
                rs.getObject("submitted_at", java.time.OffsetDateTime.class), rs.getString("reviewed_by"),
                rs.getObject("reviewed_at", java.time.OffsetDateTime.class), rs.getString("review_reason"),
                rs.getObject("published_at", java.time.OffsetDateTime.class),
                rs.getInt("chunk_count"), rs.getInt("version"));
    }

    static String sha256(String content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(content.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void require(String value, String message) {
        if (value == null || value.isBlank()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static void requireLimit(int limit) {
        if (limit < 1 || limit > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be between 1 and 200");
        }
    }

    private record StagedDocument(UUID id, String owner, String source, String contentType,
                                  String content, String digest, KnowledgeDocumentStatus status) { }
}
