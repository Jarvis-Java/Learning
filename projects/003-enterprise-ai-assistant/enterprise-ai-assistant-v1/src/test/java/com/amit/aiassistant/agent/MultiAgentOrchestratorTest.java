package com.amit.aiassistant.agent;

import com.amit.aiassistant.service.HybridRetrievalService;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MultiAgentOrchestratorTest {
    @Test void rejectsMissingTenantBeforeCallingModels() {
        ChatClient chat = mock(ChatClient.class);
        HybridRetrievalService retrieval = mock(HybridRetrievalService.class);
        var orchestrator = new MultiAgentOrchestrator(chat, retrieval);
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> orchestrator.run("", "prepare report"))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(chat, retrieval);
    }
}
