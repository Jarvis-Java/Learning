package com.amit.aiassistant.evaluation;
public record EvaluationResult(double tokenPrecision, double tokenRecall,
                               double f1, int expectedTokens, int actualTokens) { }
