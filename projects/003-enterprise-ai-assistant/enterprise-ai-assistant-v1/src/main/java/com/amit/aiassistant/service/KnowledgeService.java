package com.amit.aiassistant.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Tenant-scoped document ingestion and retrieval.
 *
 * A one-way SHA-256 key is stored instead of a username. Retrieval always
 * applies a vector-store metadata filter, so a caller cannot retrieve another
 * authenticated user's chunks by changing the query text.
 */
@Service
public class KnowledgeService {
    private static final String TENANT_METADATA_KEY = "tenantKey";

    private final VectorStore vectorStore;
    private final TextChunker chunker;
    private final int chunkSize;
    private final int overlap;

    public KnowledgeService(VectorStore vectorStore, TextChunker chunker,
            @Value("${app.documents.chunk-size:1000}") int chunkSize,
            @Value("${app.documents.chunk-overlap:150}") int overlap) {
        if (chunkSize < 100 || overlap < 0 || overlap >= chunkSize) {
            throw new IllegalArgumentException("Invalid document chunk configuration");
        }
        this.vectorStore = vectorStore;
        this.chunker = chunker;
        this.chunkSize = chunkSize;
        this.overlap = overlap;
    }

    public int ingest(String owner, String source, String text, Map<String, Object> extraMetadata) {
        requireOwner(owner);
        if (source == null || source.isBlank()) {
            throw new IllegalArgumentException("Document source must not be blank");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Document text must not be blank");
        }

        List<String> chunks = chunker.chunk(text, chunkSize, overlap);
        if (chunks.isEmpty()) {
            return 0;
        }

        String tenantKey = tenantKey(owner);
        String documentId = UUID.randomUUID().toString();
        List<Document> documents = new ArrayList<>(chunks.size());

        for (int index = 0; index < chunks.size(); index++) {
            Map<String, Object> metadata = new HashMap<>(extraMetadata);
            metadata.put("source", source);
            metadata.put("chunk", index);
            metadata.put("documentId", documentId);
            metadata.put(TENANT_METADATA_KEY, tenantKey);
            documents.add(new Document(chunks.get(index), metadata));
        }

        vectorStore.add(documents);
        return documents.size();
    }

    public List<Document> search(String owner, String query, int topK) {
        requireOwner(owner);
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("Search query must not be blank");
        }
        if (topK < 1 || topK > 20) {
            throw new IllegalArgumentException("topK must be between 1 and 20");
        }

        // tenantKey is a fixed-length hexadecimal digest, so it cannot inject
        // operators or literals into the Spring AI filter expression.
        String filter = TENANT_METADATA_KEY + " == '" + tenantKey(owner) + "'";
        return vectorStore.similaritySearch(SearchRequest.builder()
                .query(query)
                .topK(topK)
                .filterExpression(filter)
                .build());
    }

    static String tenantKey(String owner) {
        requireOwner(owner);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(owner.strip().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void requireOwner(String owner) {
        if (owner == null || owner.isBlank()) {
            throw new IllegalArgumentException("Authenticated owner is required");
        }
    }
}
