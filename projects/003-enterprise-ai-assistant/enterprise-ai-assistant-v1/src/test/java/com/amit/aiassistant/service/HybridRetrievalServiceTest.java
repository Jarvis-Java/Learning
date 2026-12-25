package com.amit.aiassistant.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class HybridRetrievalServiceTest {
    @Test
    void mergesSemanticAndKeywordCandidatesAndPrefersRepeatedEvidence() {
        KnowledgeService knowledge = mock(KnowledgeService.class);
        Document shared = new Document("PostgreSQL vector index improves semantic retrieval",
                Map.of("source", "architecture.md", "documentId", "doc-1", "chunk", 0));
        Document semanticOnly = new Document("A general overview of application architecture",
                Map.of("source", "overview.md", "documentId", "doc-2", "chunk", 1));
        Document lexicalOnly = new Document("PostgreSQL index maintenance and query tuning",
                Map.of("source", "database.md", "documentId", "doc-3", "chunk", 2));
        when(knowledge.search("alice", "PostgreSQL vector index", 12)).thenReturn(List.of(shared, semanticOnly));
        when(knowledge.search("alice", "keywords postgresql vector index", 12)).thenReturn(List.of(shared, lexicalOnly));

        var results = new HybridRetrievalService(knowledge).retrieve("alice", "PostgreSQL vector index", 3);

        assertThat(results).hasSize(3);
        assertThat(results.getFirst().source()).isEqualTo("architecture.md");
        assertThat(results.getFirst().fusionScore()).isGreaterThan(results.get(1).fusionScore());
        verify(knowledge, times(2)).search(eq("alice"), anyString(), eq(12));
    }

    @Test
    void validatesTopK() {
        HybridRetrievalService service = new HybridRetrievalService(mock(KnowledgeService.class));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.retrieve("alice", "hello", 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
