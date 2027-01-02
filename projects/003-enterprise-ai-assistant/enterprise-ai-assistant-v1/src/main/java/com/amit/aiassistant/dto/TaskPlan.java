package com.amit.aiassistant.dto;

import java.util.List;

public record TaskPlan(String title, String objective, List<String> steps, List<String> risks,
                       List<String> assumptions) { }
