package com.example.concurrent_order_processing.events.handler;

import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.PaymentCompletedEvent;
import com.example.concurrent_order_processing.notification.enums.NotificationType;
import com.example.concurrent_order_processing.notification.service.NotificationService;
import com.example.concurrent_order_processing.order.service.OrderService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PaymentCompletedEventHandlerTest {

    @Mock
    private OrderService orderService;

    @Mock
    private NotificationService notificationService;

    private PaymentCompletedEventHandler handler;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        handler = new PaymentCompletedEventHandler(
                objectMapper,
                orderService,
                notificationService
        );
    }

    @Test
    void shouldSupportPaymentCompletedEvent() {
        assertThat(handler.supports()).isEqualTo(EventType.PAYMENT_COMPLETED);
    }

    @Test
    void shouldMarkOrderAsPaidAndCreateNotificationWhenPaymentCompleted()
            throws Exception {

        UUID eventId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        PaymentCompletedEvent event = new PaymentCompletedEvent(
                paymentId,
                userId,
                orderId,
                BigDecimal.valueOf(50000),
                "tx-123"
        );

        EventEnvelope envelope = new EventEnvelope(
                eventId,
                AggregateType.PAYMENT,
                paymentId,
                EventType.PAYMENT_COMPLETED,
                objectMapper.writeValueAsString(event),
                "test-correlation-id"
        );

        handler.handle(envelope);

        verify(orderService).markAsPaid(orderId);

        verify(notificationService).createNotification(
                eq(userId),
                eq(NotificationType.PAYMENT_COMPLETED),
                contains("payment")
        );
    }
}