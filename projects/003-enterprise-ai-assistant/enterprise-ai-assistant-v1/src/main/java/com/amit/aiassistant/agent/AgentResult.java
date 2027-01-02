package com.amit.aiassistant.agent;
import java.time.Instant;
import java.util.List;
public record AgentResult(String runId, String objective, String plan, String research,
                          String execution, String review, List<String> sources,
                          String status, Instant completedAt) { }
