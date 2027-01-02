package com.amit.aiassistant.agent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record AgentTask(@NotBlank @Size(max=8000) String objective) { }
