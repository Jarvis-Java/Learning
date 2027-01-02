package com.amit.aiassistant.service;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class HybridRetrievalService {
    private static final Pattern TOKEN = Pattern.compile("[\\p{L}\\p{N}]{2,}");
    private static final int RRF_K = 60;
    private final KnowledgeService knowledge;

    public HybridRetrievalService(KnowledgeService knowledge) { this.knowledge = knowledge; }

    public List<RetrievedChunk> retrieve(String owner, String query, int topK) {
        if (query == null || query.isBlank()) throw new IllegalArgumentException("Query must not be blank");
        if (topK < 1 || topK > 20) throw new IllegalArgumentException("topK must be between 1 and 20");
        int candidateLimit = Math.min(20, Math.max(topK * 4, 8));
        List<Document> semantic = knowledge.search(owner, query, candidateLimit);
        String lexicalQuery = lexicalQuery(query);
        List<Document> lexical = knowledge.search(owner, lexicalQuery, candidateLimit);

        Map<String, Candidate> candidates = new LinkedHashMap<>();
        addRanked(candidates, semantic, "semantic");
        addRanked(candidates, lexical, "lexical");
        Set<String> terms = terms(query);
        List<Candidate> ranked = candidates.values().stream()
                .peek(c -> c.lexicalCoverage = lexicalCoverage(c.document.getText(), terms))
                .sorted(Comparator.comparingDouble(Candidate::finalScore).reversed())
                .toList();

        List<Candidate> selected = new ArrayList<>();
        Set<String> sources = new HashSet<>();
        for (Candidate c : ranked) {
            String source = String.valueOf(c.document.getMetadata().getOrDefault("source", "unknown"));
            if (sources.add(source) && selected.size() < topK) selected.add(c);
        }
        for (Candidate c : ranked) {
            if (selected.size() >= topK) break;
            if (!selected.contains(c)) selected.add(c);
        }
        return selected.stream().map(c -> new RetrievedChunk(c.document.getText(),
                String.valueOf(c.document.getMetadata().getOrDefault("source", "unknown")),
                String.valueOf(c.document.getMetadata().getOrDefault("documentId", "unknown")),
                number(c.document.getMetadata().get("chunk")), round(c.finalScore()),
                round(c.rrfScore), round(c.lexicalCoverage))).toList();
    }

    private static void addRanked(Map<String, Candidate> target, List<Document> documents, String channel) {
        for (int i = 0; i < documents.size(); i++) {
            Document d = documents.get(i);
            String key = String.valueOf(d.getMetadata().getOrDefault("documentId", "")) + ":"
                    + String.valueOf(d.getMetadata().getOrDefault("chunk", "")) + ":" + d.getText().hashCode();
            Candidate c = target.computeIfAbsent(key, ignored -> new Candidate(d));
            c.rrfScore += 1.0 / (RRF_K + i + 1);
            c.channels.add(channel);
        }
    }

    private static String lexicalQuery(String query) {
        return "keywords " + terms(query).stream().limit(12).collect(Collectors.joining(" "));
    }

    private static Set<String> terms(String text) {
        Set<String> result = new LinkedHashSet<>();
        var matcher = TOKEN.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String token = matcher.group();
            if (!Set.of("the", "and", "for", "with", "from", "that", "this", "what",
                    "when", "where", "which", "how", "does", "are", "was", "were").contains(token)) result.add(token);
        }
        return result;
    }

    private static double lexicalCoverage(String content, Set<String> terms) {
        if (terms.isEmpty() || content == null || content.isBlank()) return 0;
        String normalized = content.toLowerCase(Locale.ROOT);
        return (double) terms.stream().filter(normalized::contains).count() / terms.size();
    }

    private static int number(Object value) {
        if (value instanceof Number n) return n.intValue();
        try { return Integer.parseInt(String.valueOf(value)); }
        catch (RuntimeException ignored) { return -1; }
    }
    private static double round(double value) { return Math.round(value * 10000.0) / 10000.0; }

    private static final class Candidate {
        private final Document document;
        private final Set<String> channels = new HashSet<>();
        private double rrfScore;
        private double lexicalCoverage;
        private Candidate(Document document) { this.document = document; }
        private double finalScore() {
            return rrfScore + (0.15 * lexicalCoverage) + (channels.size() > 1 ? 0.002 : 0);
        }
    }

    public record RetrievedChunk(String content, String source, String documentId, int chunk,
                                 double score, double fusionScore, double lexicalCoverage) { }
}
