package com.amit.aiassistant.evaluation;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Transparent lexical baseline for regression tests; not a semantic judge. */
@Service
public class RagEvaluationService {
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]{2,}");

    public EvaluationResult evaluate(String expected, String actual) {
        Set<String> reference = tokens(expected);
        Set<String> candidate = tokens(actual);
        if (reference.isEmpty() && candidate.isEmpty()) return new EvaluationResult(1, 1, 1, 0, 0);
        if (reference.isEmpty() || candidate.isEmpty())
            return new EvaluationResult(0, 0, 0, reference.size(), candidate.size());
        Set<String> overlap = new HashSet<>(reference);
        overlap.retainAll(candidate);
        double precision = (double) overlap.size() / candidate.size();
        double recall = (double) overlap.size() / reference.size();
        double f1 = precision + recall == 0 ? 0 : 2 * precision * recall / (precision + recall);
        return new EvaluationResult(round(precision), round(recall), round(f1), reference.size(), candidate.size());
    }

    private static Set<String> tokens(String value) {
        if (value == null || value.isBlank()) return Set.of();
        var matcher = WORD.matcher(value.toLowerCase(Locale.ROOT));
        Set<String> tokens = new HashSet<>();
        while (matcher.find()) tokens.add(matcher.group());
        return tokens;
    }
    private static double round(double value) { return Math.round(value * 10000.0) / 10000.0; }
}
