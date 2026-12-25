package com.amit.aiassistant.controller;

import com.amit.aiassistant.service.UsageBudgetService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/usage")
public class UsageController {
    private final UsageBudgetService usage;

    public UsageController(UsageBudgetService usage) {
        this.usage = usage;
    }

    @GetMapping("/me")
    public Map<String, Object> myUsage(Authentication authentication) {
        return usage.usageForToday(authentication.getName());
    }
}
