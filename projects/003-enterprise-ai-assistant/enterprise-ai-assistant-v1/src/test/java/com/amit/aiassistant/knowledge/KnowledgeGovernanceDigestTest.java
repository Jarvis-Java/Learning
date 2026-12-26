package com.amit.aiassistant.knowledge;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class KnowledgeGovernanceDigestTest {
    @Test
    void sha256IsStableAndContentSensitive() {
        String first = KnowledgeGovernanceService.sha256("policy version one");
        assertEquals(first, KnowledgeGovernanceService.sha256("policy version one"));
        assertNotEquals(first, KnowledgeGovernanceService.sha256("policy version two"));
        assertEquals(64, first.length());
    }
}
