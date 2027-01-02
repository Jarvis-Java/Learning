package com.amit.aiassistant.service;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class KnowledgeServiceTest {

    private final VectorStore vectorStore = mock(VectorStore.class);
    private final KnowledgeService service = new KnowledgeService(vectorStore, new TextChunker(), 120, 20);

    @Test
    void ingestionStoresTenantKeyAndStableDocumentIdAcrossChunks() {
        String text = "Enterprise AI knowledge content. ".repeat(20);

        int count = service.ingest("alice", "handbook", text, Map.of("contentType", "text/plain"));

        assertThat(count).isGreaterThan(1);
        @SuppressWarnings("unchecked")
        var captor = org.mockito.ArgumentCaptor.forClass(List.class);
        verify(vectorStore).add(captor.capture());
        List<Document> saved = (List<Document>) captor.getValue();

        assertThat(saved).allSatisfy(document ->
                assertThat(document.getMetadata().get("tenantKey"))
                        .isEqualTo(KnowledgeService.tenantKey("alice")));
        assertThat(saved.stream().map(d -> d.getMetadata().get("documentId")).distinct()).hasSize(1);
    }

    @Test
    void searchAlwaysAppliesOwnerFilter() {
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of());

        service.search("alice", "deployment guide", 3);

        var captor = org.mockito.ArgumentCaptor.forClass(SearchRequest.class);
        verify(vectorStore).similaritySearch(captor.capture());
        assertThat(captor.getValue().getFilterExpression()).isNotNull();
        assertThat(captor.getValue().getFilterExpression().toString())
                .contains(KnowledgeService.tenantKey("alice"));
    }

    @Test
    void differentOwnersReceiveDifferentOpaqueTenantKeys() {
        assertThat(KnowledgeService.tenantKey("alice"))
                .isNotEqualTo(KnowledgeService.tenantKey("bob"));
    }

    @Test
    void rejectsMissingOwnerAndInvalidTopK() {
        assertThatThrownBy(() -> service.search(" ", "query", 5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search("alice", "query", 21))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
