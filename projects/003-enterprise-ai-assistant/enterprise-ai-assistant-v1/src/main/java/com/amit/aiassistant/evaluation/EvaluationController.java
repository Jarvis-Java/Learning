package com.amit.aiassistant.evaluation;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/evaluations")
public class EvaluationController {
    private final RagEvaluationService evaluator;
    public EvaluationController(RagEvaluationService evaluator) { this.evaluator = evaluator; }

    @PostMapping("/answer")
    public EvaluationResult evaluate(@Valid @RequestBody EvaluationCase request) {
        if (request.actualAnswer() == null || request.actualAnswer().isBlank())
            throw new IllegalArgumentException("actualAnswer must not be blank");
        return evaluator.evaluate(request.expectedAnswer(), request.actualAnswer());
    }
}
