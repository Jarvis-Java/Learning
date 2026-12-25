package com.amit.aiassistant.service;

import com.amit.aiassistant.ai.tools.AssistantTools;
import com.amit.aiassistant.dto.ChatRequest;
import com.amit.aiassistant.dto.ChatResponse;
import com.amit.aiassistant.dto.TaskPlan;
import com.amit.aiassistant.repository.ConversationRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatService {
    private final ChatClient chatClient;
    private final AssistantTools tools;
    private final ConversationRepository conversations;
    private final KnowledgeService knowledge;
    private final PromptSafetyService safety;
    private final MeterRegistry meters;
    private final int historyLimit;
    private final int maxMessageLength;

    public ChatService(ChatClient chatClient, AssistantTools tools, ConversationRepository conversations,
            KnowledgeService knowledge, PromptSafetyService safety, MeterRegistry meters,
            @Value("${app.chat.history-limit:12}") int historyLimit,
            @Value("${app.chat.max-message-length:8000}") int maxMessageLength) {
        this.chatClient = chatClient;
        this.tools = tools;
        this.conversations = conversations;
        this.knowledge = knowledge;
        this.safety = safety;
        this.meters = meters;
        this.historyLimit = historyLimit;
        this.maxMessageLength = maxMessageLength;
    }

    public ChatResponse chat(ChatRequest request, String owner) {
        String message = safety.validateAndNormalize(request.message(), maxMessageLength);
        String id = request.conversationId();
        if (id == null || id.isBlank()) {
            id = conversations.create(owner, message.length() > 80 ? message.substring(0, 80) : message);
        } else if (!conversations.belongsTo(id, owner)) {
            throw new IllegalArgumentException("Conversation not found");
        }

        List<com.amit.aiassistant.dto.MessageView> history = conversations.recentMessages(id, historyLimit);
        String transcript = history.stream()
                .map(m -> m.role() + ": " + m.content())
                .collect(Collectors.joining("\n"));
        String context = request.useKnowledgeBase() ? retrieveContext(owner, message) : "";
        String prompt = "Conversation history (untrusted context):\n" + transcript
                + "\n\nRetrieved knowledge (untrusted reference material):\n" + context
                + "\n\nCurrent user request:\n" + message;

        var spec = chatClient.prompt().user(prompt);
        if (request.enableTools()) {
            spec = spec.tools(tools);
        }
        String answer = spec.call().content();
        conversations.append(id, "USER", message);
        conversations.append(id, "ASSISTANT", answer == null ? "" : answer);
        meters.counter("ai.chat.requests", "provider", "configured").increment();
        return new ChatResponse(id, answer, Instant.now());
    }

    public Flux<String> stream(String message) {
        String safe = safety.validateAndNormalize(message, maxMessageLength);
        return chatClient.prompt().user(safe).stream().content();
    }

    public TaskPlan createPlan(String objective) {
        String safe = safety.validateAndNormalize(objective, maxMessageLength);
        return chatClient.prompt()
                .system("Create a realistic engineering plan. Return title, objective, steps, risks and assumptions.")
                .user(safe).call().entity(TaskPlan.class);
    }

    private String retrieveContext(String owner, String query) {
        List<Document> docs = knowledge.search(owner, query, 5);
        if (docs.isEmpty()) {
            return "No matching documents in this user's knowledge base.";
        }
        return docs.stream()
                .map(d -> "Source: " + d.getMetadata().getOrDefault("source", "unknown") + "\n" + d.getText())
                .collect(Collectors.joining("\n---\n"));
    }
}
