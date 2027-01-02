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
    void weeklyExportIsMeteredAuditedAndNotCacheable() {
        FeedbackAnalyticsService analytics = mock(FeedbackAnalyticsService.class);
        FeedbackAnalyticsQueryBudget budget = mock(FeedbackAnalyticsQueryBudget.class);
        AuditService audit = mock(AuditService.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        var from = LocalDate.parse("2026-12-01");
        var to = LocalDate.parse("2026-12-31");
        var auth = new UsernamePasswordAuthenticationToken("admin", "n/a");
        when(analytics.weekly(from, to)).thenReturn(List.of(
                new FeedbackAnalyticsWeek(LocalDate.parse("2026-11-30"), 8, 3.75, 4, 2, 0.5)));
        when(request.getHeader("X-Correlation-ID")).thenReturn("trace-123");

        var response = new FeedbackAnalyticsController(analytics, budget, audit)
                .export(from, to, FeedbackAnalyticsExportGrain.WEEKLY, auth, request);

        assertEquals("text/csv;charset=UTF-8", response.getHeaders().getContentType().toString());
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertTrue(response.getHeaders().getFirst("Content-Disposition").contains("feedback-weekly-"));
        assertTrue(new String(response.getBody(), java.nio.charset.StandardCharsets.UTF_8)
                .contains("2026-11-30,8,3.7500,4,2,0.5000"));
        verify(budget).consume("admin");
        verify(audit).record("admin", "FEEDBACK_ANALYTICS_EXPORT", "FEEDBACK_ANALYTICS",
                "WEEKLY:2026-12-01/2026-12-31", "SUCCESS", "trace-123");
    }

    @Test
    void dropsUntrustedCorrelationIdentifiers() {
        assertNull(FeedbackAnalyticsController.safeCorrelationId("trace\nforged"));
        assertNull(FeedbackAnalyticsController.safeCorrelationId("x".repeat(65)));
        assertEquals("trace-123", FeedbackAnalyticsController.safeCorrelationId("trace-123"));
    }
}
