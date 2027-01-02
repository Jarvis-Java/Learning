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

/** Tenant-scoped vector ingestion and retrieval. User uploads are staged through governance. */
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

    /** Compatibility entry point for trusted internal seed/re-index operations. */
    public int ingest(String owner, String source, String text, Map<String, Object> extraMetadata) {
        return ingestApproved(owner, source, text,
                String.valueOf(extraMetadata.getOrDefault("contentType", "text/plain")),
                sha256(text), UUID.randomUUID().toString(), extraMetadata);
    }

    public int ingestApproved(String owner, String source, String text, String contentType,
                              String contentSha256, String documentId) {
        return ingestApproved(owner, source, text, contentType, contentSha256, documentId, Map.of());
    }

    private int ingestApproved(String owner, String source, String text, String contentType,
                               String contentSha256, String documentId, Map<String, Object> extraMetadata) {
        requireOwner(owner);
        if (source == null || source.isBlank()) throw new IllegalArgumentException("Document source must not be blank");
        if (text == null || text.isBlank()) throw new IllegalArgumentException("Document text must not be blank");
        List<String> chunks = chunker.chunk(text, chunkSize, overlap);
        if (chunks.isEmpty()) return 0;

        List<Document> documents = new ArrayList<>(chunks.size());
        for (int index = 0; index < chunks.size(); index++) {
            Map<String, Object> metadata = new HashMap<>(extraMetadata);
            metadata.put("source", source);
            metadata.put("chunk", index);
            metadata.put("documentId", documentId);
            metadata.put("contentType", contentType);
            metadata.put("contentSha256", contentSha256);
            metadata.put("publicationState", "PUBLISHED");
            metadata.put(TENANT_METADATA_KEY, tenantKey(owner));
            documents.add(new Document(chunks.get(index), metadata));
        }

        // Retry replaces this document's previous chunks instead of duplicating them.
        vectorStore.delete("documentId == '" + documentId + "'");
        vectorStore.add(documents);
        return documents.size();
    }

    public List<Document> search(String owner, String query, int topK) {
        requireOwner(owner);
        if (query == null || query.isBlank()) throw new IllegalArgumentException("Search query must not be blank");
        if (topK < 1 || topK > 20) throw new IllegalArgumentException("topK must be between 1 and 20");
        String filter = TENANT_METADATA_KEY + " == '" + tenantKey(owner)
                + "' && (publicationState == 'PUBLISHED' || publicationState is null)";
        return vectorStore.similaritySearch(SearchRequest.builder()
                .query(query).topK(topK).filterExpression(filter).build());
    }

    static String tenantKey(String owner) {
        requireOwner(owner);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(owner.strip().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static String sha256(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static void requireOwner(String owner) {
        if (owner == null || owner.isBlank()) throw new IllegalArgumentException("Authenticated owner is required");
    }
}
