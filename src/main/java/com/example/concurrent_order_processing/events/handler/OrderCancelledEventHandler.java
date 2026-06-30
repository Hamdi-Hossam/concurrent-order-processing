package com.example.concurrent_order_processing.events.handler;

import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.OrderCancelledEvent;
import com.example.concurrent_order_processing.events.model.PaymentCompletedEvent;
import com.example.concurrent_order_processing.notification.enums.NotificationType;
import com.example.concurrent_order_processing.notification.service.NotificationService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class OrderCancelledEventHandler implements EventHandler {
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @Override
    public EventType supports() {
        return EventType.ORDER_CANCELLED;
    }

    @Override
    public void handle(EventEnvelope envelope) {
        try {
            OrderCancelledEvent event =
                    objectMapper.readValue(
                            envelope.payload(),
                            OrderCancelledEvent.class
                    );
            notificationService.createNotification(
                    event.userId(),
                    NotificationType.ORDER_CANCELLED,
                    "Your order has been cancelled."
            );
        }catch(JsonProcessingException ex){
            throw new RuntimeException(
                    "Failed to parse ORDER_CANCELLED event",
                    ex
            );
        }
    }
}