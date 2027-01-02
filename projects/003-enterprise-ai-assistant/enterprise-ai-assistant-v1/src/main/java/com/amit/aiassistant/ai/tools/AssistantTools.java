package com.amit.aiassistant.ai.tools;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

@Component
public class AssistantTools {
    private static final Map<String, String> DEMO_ORDERS = Map.of(
            "DEMO-1001", "Packed - estimated delivery in 2 business days",
            "DEMO-1002", "Shipped - tracking number DEMO-TRACK-2002");

    @Tool(description = "Look up the status of a sample demonstration order by order ID. Only demo IDs are supported.")
    public String lookupDemoOrder(String orderId) {
        return DEMO_ORDERS.getOrDefault(orderId, "No demonstration order found for that ID.");
    }

    @Tool(description = "Get the current date and time in Asia/Kolkata.")
    public String currentIndiaDateTime() {
        return LocalDateTime.now(ZoneId.of("Asia/Kolkata")).toString();
    }
}
