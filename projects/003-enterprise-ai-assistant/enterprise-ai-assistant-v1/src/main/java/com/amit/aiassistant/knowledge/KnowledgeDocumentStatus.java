package com.amit.aiassistant.knowledge;

public enum KnowledgeDocumentStatus {
    SUBMITTED, APPROVED, REJECTED, PUBLISHED;

    public boolean canTransitionTo(KnowledgeDocumentStatus next) {
        return switch (this) {
            case SUBMITTED -> next == APPROVED || next == REJECTED;
            case APPROVED -> next == PUBLISHED;
            case REJECTED, PUBLISHED -> false;
        };
    }
}
