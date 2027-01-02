package com.amit.aiassistant.agent;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/agents")
public class AgentController {
    private final MultiAgentOrchestrator orchestrator;
    public AgentController(MultiAgentOrchestrator orchestrator) { this.orchestrator = orchestrator; }

    @PostMapping("/run")
    public AgentResult run(@Valid @RequestBody AgentTask task, Authentication authentication) {
        return orchestrator.run(authentication.getName(), task.objective());
    }
}
