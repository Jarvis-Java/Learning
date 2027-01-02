package com.amit.aiassistant.controller;

import com.amit.aiassistant.service.UsageBudgetService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/usage")
public class AdminUsageController {
    private final UsageBudgetService usage;

    public AdminUsageController(UsageBudgetService usage) {
        this.usage = usage;
    }

    @GetMapping("/top")
    public List<Map<String, Object>> top(@RequestParam(defaultValue = "20") int limit) {
        return usage.topUsage(limit);
    }
}
