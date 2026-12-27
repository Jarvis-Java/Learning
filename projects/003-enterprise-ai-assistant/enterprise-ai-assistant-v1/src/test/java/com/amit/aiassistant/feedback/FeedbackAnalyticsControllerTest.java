package com.amit.aiassistant.feedback;

import com.amit.aiassistant.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FeedbackAnalyticsControllerTest {
    @Test
    void consumesBudgetBeforeReadingAndRecordsMetadataOnlyAudit() {
        FeedbackAnalyticsService analytics = mock(FeedbackAnalyticsService.class);
        FeedbackAnalyticsQueryBudget budget = mock(FeedbackAnalyticsQueryBudget.class);
        AuditService audit = mock(AuditService.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        var authentication = new UsernamePasswordAuthenticationToken("admin@example.test", "n/a");
        var from = LocalDate.parse("2026-12-01");
        var to = LocalDate.parse("2026-12-02");
        when(request.getHeader("X-Correlation-ID")).thenReturn("trace-123");
        when(analytics.daily(from, to)).thenReturn(List.of());

        FeedbackAnalyticsController controller = new FeedbackAnalyticsController(analytics, budget, audit);
        assertTrue(controller.daily(from, to, authentication, request).isEmpty());

        var order = inOrder(budget, analytics, audit);
        order.verify(budget).consume("admin@example.test");
        order.verify(analytics).daily(from, to);
        order.verify(audit).record("admin@example.test", "FEEDBACK_ANALYTICS_READ", "FEEDBACK_ANALYTICS",
                "2026-12-01/2026-12-02", "SUCCESS", "trace-123");
    }

    @Test
    void doesNotRunAnalyticsWhenBudgetIsExhausted() {
        FeedbackAnalyticsService analytics = mock(FeedbackAnalyticsService.class);
        FeedbackAnalyticsQueryBudget budget = mock(FeedbackAnalyticsQueryBudget.class);
        AuditService audit = mock(AuditService.class);
        doThrow(new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.TOO_MANY_REQUESTS)).when(budget).consume("admin");
        var controller = new FeedbackAnalyticsController(analytics, budget, audit);
        var auth = new UsernamePasswordAuthenticationToken("admin", "n/a");

        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> controller.daily(LocalDate.now(), LocalDate.now(), auth, mock(HttpServletRequest.class)));
        verifyNoInteractions(analytics, audit);
    }

    @Test
    void dropsUntrustedCorrelationIdentifiers() {
        assertNull(FeedbackAnalyticsController.safeCorrelationId("trace\nforged"));
        assertNull(FeedbackAnalyticsController.safeCorrelationId("x".repeat(65)));
        assertEquals("trace-123", FeedbackAnalyticsController.safeCorrelationId("trace-123"));
    }
}
