package com.amit.aiassistant.feedback;

import com.amit.aiassistant.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/v1/admin/feedback")
@PreAuthorize("hasRole('ADMIN')")
public class FeedbackAnalyticsController {
    private static final Pattern SAFE_CORRELATION_ID = Pattern.compile("[A-Za-z0-9._:-]{1,64}");
    private final FeedbackAnalyticsService analytics;
    private final FeedbackAnalyticsQueryBudget queryBudget;
    private final AuditService audit;

    public FeedbackAnalyticsController(FeedbackAnalyticsService analytics,
                                       FeedbackAnalyticsQueryBudget queryBudget,
                                       AuditService audit) {
        this.analytics = analytics;
        this.queryBudget = queryBudget;
        this.audit = audit;
    }

    @GetMapping("/query-budget")
    public FeedbackAnalyticsQueryBudgetStatus queryBudget(Authentication authentication) {
        return queryBudget.status(authentication.getName());
    }

    @GetMapping("/daily")
    public List<FeedbackAnalyticsDay> daily(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication,
            HttpServletRequest request) {
        queryBudget.consume(authentication.getName());
        List<FeedbackAnalyticsDay> result = analytics.daily(from, to);
        audit.record(authentication.getName(), "FEEDBACK_ANALYTICS_READ", "FEEDBACK_ANALYTICS",
                from + "/" + to, "SUCCESS", safeCorrelationId(request.getHeader("X-Correlation-ID")));
        return result;
    }

    @GetMapping("/weekly")
    public List<FeedbackAnalyticsWeek> weekly(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication,
            HttpServletRequest request) {
        queryBudget.consume(authentication.getName());
        List<FeedbackAnalyticsWeek> result = analytics.weekly(from, to);
        audit.record(authentication.getName(), "FEEDBACK_ANALYTICS_WEEKLY_READ", "FEEDBACK_ANALYTICS",
                from + "/" + to, "SUCCESS", safeCorrelationId(request.getHeader("X-Correlation-ID")));
        return result;
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<byte[]> export(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "WEEKLY") FeedbackAnalyticsExportGrain grain,
            Authentication authentication,
            HttpServletRequest request) {
        queryBudget.consume(authentication.getName());
        byte[] csv = switch (grain) {
            case DAILY -> FeedbackAnalyticsCsvExporter.daily(analytics.daily(from, to));
            case WEEKLY -> FeedbackAnalyticsCsvExporter.weekly(analytics.weekly(from, to));
        };
        audit.record(authentication.getName(), "FEEDBACK_ANALYTICS_EXPORT", "FEEDBACK_ANALYTICS",
                grain + ":" + from + "/" + to, "SUCCESS",
                safeCorrelationId(request.getHeader("X-Correlation-ID")));
        String filename = "feedback-" + grain.name().toLowerCase(java.util.Locale.ROOT)
                + "-" + from + "-" + to + ".csv";
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(csv);
    }

    static String safeCorrelationId(String value) {
        return value != null && SAFE_CORRELATION_ID.matcher(value).matches() ? value : null;
    }
}
