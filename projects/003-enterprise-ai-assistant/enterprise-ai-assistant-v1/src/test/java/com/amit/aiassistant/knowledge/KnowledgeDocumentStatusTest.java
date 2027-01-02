package com.amit.aiassistant.knowledge;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KnowledgeDocumentStatusTest {
    @Test
    void submissionCanBeApprovedOrRejectedOnly() {
        assertTrue(KnowledgeDocumentStatus.SUBMITTED.canTransitionTo(KnowledgeDocumentStatus.APPROVED));
        assertTrue(KnowledgeDocumentStatus.SUBMITTED.canTransitionTo(KnowledgeDocumentStatus.REJECTED));
        assertFalse(KnowledgeDocumentStatus.SUBMITTED.canTransitionTo(KnowledgeDocumentStatus.PUBLISHED));
    }

    @Test
    void approvedDocumentCanOnlyBePublished() {
        assertTrue(KnowledgeDocumentStatus.APPROVED.canTransitionTo(KnowledgeDocumentStatus.PUBLISHED));
        assertFalse(KnowledgeDocumentStatus.APPROVED.canTransitionTo(KnowledgeDocumentStatus.REJECTED));
    }

    @Test
    void terminalStatesCannotBeReopened() {
        assertFalse(KnowledgeDocumentStatus.REJECTED.canTransitionTo(KnowledgeDocumentStatus.APPROVED));
        assertFalse(KnowledgeDocumentStatus.PUBLISHED.canTransitionTo(KnowledgeDocumentStatus.APPROVED));
    }
}
