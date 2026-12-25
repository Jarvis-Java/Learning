package com.amit.aiassistant.controller;

import com.amit.aiassistant.dto.ChatRequest;
import com.amit.aiassistant.dto.ChatResponse;
import com.amit.aiassistant.dto.TaskPlan;
import com.amit.aiassistant.service.ChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {
    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request, Authentication auth) {
        return chatService.chat(request, auth.getName());
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> stream(@RequestParam @NotBlank @Size(max = 8000) String message) {
        return chatService.stream(message);
    }

    @PostMapping("/plan")
    public TaskPlan plan(@Valid @RequestBody PlanRequest request) {
        return chatService.createPlan(request.objective());
    }

    public record PlanRequest(@NotBlank @Size(max = 8000) String objective) { }
}
