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
    void recordsMetadataOnlyAuditAfterSuccessfulRead() {
        FeedbackAnalyticsService analytics = mock(FeedbackAnalyticsService.class);
        AuditService audit = mock(AuditService.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        var authentication = new UsernamePasswordAuthenticationToken("admin@example.test", "n/a");
        var from = LocalDate.parse("2026-12-01");
        var to = LocalDate.parse("2026-12-02");
        when(request.getHeader("X-Correlation-ID")).thenReturn("trace-123");
        when(analytics.daily(from, to)).thenReturn(List.of());

        FeedbackAnalyticsController controller = new FeedbackAnalyticsController(analytics, audit);
        assertTrue(controller.daily(from, to, authentication, request).isEmpty());

        verify(audit).record("admin@example.test", "FEEDBACK_ANALYTICS_READ", "FEEDBACK_ANALYTICS",
                "2026-12-01/2026-12-02", "SUCCESS", "trace-123");
    }

    @Test
    void dropsUntrustedCorrelationIdentifiers() {
        assertNull(FeedbackAnalyticsController.safeCorrelationId("trace\nforged"));
        assertNull(FeedbackAnalyticsController.safeCorrelationId("x".repeat(65)));
        assertEquals("trace-123", FeedbackAnalyticsController.safeCorrelationId("trace-123"));
    }
}
