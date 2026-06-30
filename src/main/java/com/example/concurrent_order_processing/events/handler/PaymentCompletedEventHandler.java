package com.example.concurrent_order_processing.events.handler;

import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.PaymentCompletedEvent;
import com.example.concurrent_order_processing.notification.enums.NotificationType;
import com.example.concurrent_order_processing.notification.service.NotificationService;
import com.example.concurrent_order_processing.order.service.OrderService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentCompletedEventHandler implements EventHandler {

    private final ObjectMapper objectMapper;
    private final OrderService orderService;
    private final NotificationService notificationService;

    @Override
    public EventType supports() {
        return EventType.PAYMENT_COMPLETED;
    }

    @Override
    public void handle(EventEnvelope envelope) {
        try {
            PaymentCompletedEvent event =
                    objectMapper.readValue(
                            envelope.payload(),
                            PaymentCompletedEvent.class
                    );

            orderService.markAsPaid(event.orderId());
            notificationService.createNotification(
                    event.userId(),
                    NotificationType.PAYMENT_COMPLETED,
                    "Your payment has been completed successfully."
            );

        } catch (JsonProcessingException ex) {
            throw new RuntimeException(
                    "Failed to parse PAYMENT_COMPLETED event",
                    ex
            );
        }
    }
}