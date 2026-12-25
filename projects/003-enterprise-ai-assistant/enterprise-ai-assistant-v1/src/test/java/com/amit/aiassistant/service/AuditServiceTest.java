package com.amit.aiassistant.service;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class AuditServiceTest {
    @Test
    void writesOnlyEventMetadata() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        AuditService audit = new AuditService(jdbc);

        audit.record("user-1", "AI_CHAT", "CONVERSATION", "conversation-1", "SUCCESS", "trace-1");

        verify(jdbc).update(anyString(), eq("user-1"), eq("AI_CHAT"), eq("CONVERSATION"),
                eq("conversation-1"), eq("SUCCESS"), eq("trace-1"));
    }

    @Test
    void rejectsUnboundedAuditQuery() {
        AuditService audit = new AuditService(mock(JdbcTemplate.class));
        assertThatThrownBy(() -> audit.recent(201)).isInstanceOf(IllegalArgumentException.class);
    }
}
