package com.amit.aiassistant.feedback;

import com.amit.aiassistant.repository.ConversationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class FeedbackControllerTest {
    @Test
    void rejectsFeedbackForMessageOutsideOwnedConversation() {
        FeedbackService service = mock(FeedbackService.class);
        ConversationRepository conversations = mock(ConversationRepository.class);
        FeedbackController controller = new FeedbackController(service, conversations);
        var auth = new UsernamePasswordAuthenticationToken("alice", "n/a");

        when(service.submit("alice", "conversation-x", 7, new FeedbackRequest(5, null, null)))
                .thenReturn(false);

        assertThatThrownBy(() -> controller.submit("conversation-x", 7,
                new FeedbackRequest(5, null, null), auth))
                .isInstanceOf(ResponseStatusException.class);
    }
}
