package com.neighbourlink.notifications;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class OrderEventListener {
    private final NotificationEventProcessor processor;

    public OrderEventListener(NotificationEventProcessor processor) {
        this.processor = processor;
    }

    @KafkaListener(
        topics = "${app.events.order-topic:commerce.order.lifecycle.v1}",
        groupId = "${app.events.group-id:neighbourlink-notifications}"
    )
    public void onOrderEvent(String eventJson) {
        processor.process(eventJson);
    }
}
