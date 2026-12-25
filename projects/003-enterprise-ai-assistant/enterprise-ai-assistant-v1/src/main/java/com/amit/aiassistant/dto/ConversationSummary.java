package com.amit.aiassistant.dto;

import java.time.Instant;

public record ConversationSummary(String id, String title, Instant createdAt, Instant updatedAt) { }
