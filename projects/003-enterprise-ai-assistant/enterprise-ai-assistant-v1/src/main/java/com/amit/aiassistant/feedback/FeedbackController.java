package com.amit.aiassistant.feedback;

import com.amit.aiassistant.repository.ConversationRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class FeedbackController {
    private final FeedbackService feedbackService;
    private final ConversationRepository conversations;

    public FeedbackController(FeedbackService feedbackService, ConversationRepository conversations) {
        this.feedbackService = feedbackService;
        this.conversations = conversations;
    }

    @PostMapping("/conversations/{conversationId}/messages/{messageId}/feedback")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void submit(@PathVariable String conversationId, @PathVariable long messageId,
                       @Valid @RequestBody FeedbackRequest request, Authentication authentication) {
        String owner = authentication.getName();
        if (!feedbackService.submit(owner, conversationId, messageId, request)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Assistant message not found");
        }
    }

    @GetMapping("/conversations/{conversationId}/feedback")
    public List<FeedbackReceipt> list(@PathVariable String conversationId, Authentication authentication) {
        String owner = authentication.getName();
        if (!conversations.belongsTo(conversationId, owner)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found");
        }
        return feedbackService.listForConversation(owner, conversationId);
    }

    @GetMapping("/feedback/summary")
    public FeedbackSummary summary(Authentication authentication) {
        return feedbackService.summary(authentication.getName());
    }
}
