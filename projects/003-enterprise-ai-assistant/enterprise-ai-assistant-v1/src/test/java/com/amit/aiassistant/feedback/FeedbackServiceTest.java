package com.amit.aiassistant.feedback;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class FeedbackServiceTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final FeedbackService service = new FeedbackService(jdbc);

    @Test
    void storesFeedbackOnlyForOwnedAssistantMessageAndUsesUpsert() {
        when(jdbc.update(anyString(), any(), any(), any(), anyLong(), anyString(), anyString())).thenReturn(1);
        boolean saved = service.submit("alice", "conversation-1", 42,
                new FeedbackRequest(5, "helpful", "Clear answer"));

        assertThat(saved).isTrue();
        verify(jdbc).update(contains("m.role = 'ASSISTANT'"), eq(5), eq("HELPFUL"),
                eq("Clear answer"), eq(42L), eq("conversation-1"), eq("alice"));
    }

    @Test
    void reportsNotFoundWhenOwnershipPredicateMatchesNoMessage() {
        when(jdbc.update(anyString(), any(), any(), any(), anyLong(), anyString(), anyString())).thenReturn(0);
        boolean saved = service.submit("mallory", "private-conversation", 42,
                new FeedbackRequest(1, null, null));
        assertThat(saved).isFalse();
    }

    @Test
    void defaultsBlankCategoryToGeneral() {
        assertThat(new FeedbackRequest(4, "  ", null).normalizedCategory()).isEqualTo("GENERAL");
    }
}
