package com.amit.aiassistant.knowledge;

import java.util.List;

/** A bounded page; nextCursor is absent when no later page is available. */
public record KnowledgeReviewQueuePage(List<KnowledgeDocumentView> items, String nextCursor) {
    public KnowledgeReviewQueuePage {
        items = List.copyOf(items);
    }
}
