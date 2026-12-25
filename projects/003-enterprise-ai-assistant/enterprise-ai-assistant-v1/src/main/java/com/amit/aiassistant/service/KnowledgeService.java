package com.amit.aiassistant.service;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class KnowledgeService {
    private final VectorStore vectorStore;
    private final TextChunker chunker;
    private final int chunkSize;
    private final int overlap;

    public KnowledgeService(VectorStore vectorStore, TextChunker chunker,
            @Value("${app.documents.chunk-size:1000}") int chunkSize,
            @Value("${app.documents.chunk-overlap:150}") int overlap) {
        this.vectorStore=vectorStore; this.chunker=chunker; this.chunkSize=chunkSize; this.overlap=overlap;
    }
    public int ingest(String source, String text, Map<String,Object> extraMetadata) {
        List<String> chunks=chunker.chunk(text,chunkSize,overlap);
        List<Document> docs=new ArrayList<>();
        for(int i=0;i<chunks.size();i++) {
            Map<String,Object> metadata=new java.util.HashMap<>(extraMetadata);
            metadata.put("source",source); metadata.put("chunk",i); metadata.put("documentId",UUID.randomUUID().toString());
            docs.add(new Document(chunks.get(i),metadata));
        }
        if(!docs.isEmpty()) vectorStore.add(docs);
        return docs.size();
    }
    public List<Document> search(String query,int topK) {
        return vectorStore.similaritySearch(SearchRequest.builder().query(query).topK(topK).build());
    }
}
