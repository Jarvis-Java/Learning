package com.amit.aiassistant.dto;

import java.time.Instant;

public record MessageView(long id, String role, String content, Instant createdAt) { }
