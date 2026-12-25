package com.amit.aiassistant.controller;

import com.amit.aiassistant.dto.ConversationSummary;
import com.amit.aiassistant.dto.MessageView;
import com.amit.aiassistant.repository.ConversationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/conversations")
public class ConversationController {
    private final ConversationRepository repository;
    public ConversationController(ConversationRepository repository){this.repository=repository;}
    @GetMapping public List<ConversationSummary> list(Authentication auth){return repository.list(auth.getName());}
    @GetMapping("/{id}/messages") public List<MessageView> messages(@PathVariable String id,Authentication auth){
        requireOwner(id,auth); return repository.allMessages(id);
    }
    @DeleteMapping("/{id}") public void delete(@PathVariable String id,Authentication auth){requireOwner(id,auth);repository.delete(id,auth.getName());}
    private void requireOwner(String id,Authentication auth){if(!repository.belongsTo(id,auth.getName())) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Conversation not found");}
}
