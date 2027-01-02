package com.amit.aiassistant.evaluation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
public record EvaluationCase(@NotBlank @Size(max=4000) String question,
                             @NotBlank @Size(max=8000) String expectedAnswer,
                             @Size(max=8000) String actualAnswer) { }
