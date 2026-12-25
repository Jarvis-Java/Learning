package com.amit.aiassistant.service;

import org.springframework.stereotype.Component;
import java.util.ArrayList;
import java.util.List;

@Component
public class TextChunker {
    public List<String> chunk(String text, int chunkSize, int overlap) {
        if (text == null || text.isBlank()) return List.of();
        if (chunkSize < 100 || overlap < 0 || overlap >= chunkSize) throw new IllegalArgumentException("Invalid chunk configuration");
        String normalized = text.replaceAll("\\s+", " ").strip();
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + chunkSize, normalized.length());
            if (end < normalized.length()) {
                int boundary = normalized.lastIndexOf(' ', end);
                if (boundary > start + chunkSize / 2) end = boundary;
            }
            chunks.add(normalized.substring(start, end).strip());
            if (end == normalized.length()) break;
            start = Math.max(end - overlap, start + 1);
        }
        return List.copyOf(chunks);
    }
}
