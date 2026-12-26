package com.amit.aiassistant.feedback;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/feedback")
@PreAuthorize("hasRole('ADMIN')")
public class FeedbackAnalyticsController {
    private final FeedbackAnalyticsService analytics;

    public FeedbackAnalyticsController(FeedbackAnalyticsService analytics) {
        this.analytics = analytics;
    }

    @GetMapping("/daily")
    public List<FeedbackAnalyticsDay> daily(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return analytics.daily(from, to);
    }
}
