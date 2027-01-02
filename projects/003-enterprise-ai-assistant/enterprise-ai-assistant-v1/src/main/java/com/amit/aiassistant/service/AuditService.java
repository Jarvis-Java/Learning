package com.amit.aiassistant.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AuditService {
    private final JdbcTemplate jdbc;

    public AuditService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Store event metadata only; never pass prompts, completions or secrets. */
    public void record(String principal, String action, String resourceType, String resourceId,
                       String outcome, String correlationId) {
        jdbc.update("""
                INSERT INTO audit_events(principal, action, resource_type, resource_id,
                                         outcome, correlation_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """, principal, action, resourceType, resourceId, outcome, correlationId);
    }

    public List<Map<String, Object>> recent(int limit) {
        if (limit < 1 || limit > 200) throw new IllegalArgumentException("limit must be between 1 and 200");
        return jdbc.queryForList("""
                SELECT id, principal, action, resource_type, resource_id,
                       outcome, correlation_id, created_at
                FROM audit_events
                ORDER BY created_at DESC
                LIMIT ?
                """, limit);
    }
}
