package com.example.concurrent_order_processing.events.handler;

import com.example.concurrent_order_processing.compensation.service.CompensationService;
import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.PaymentFailedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PaymentFailedEventHandlerTest {

    @Mock
    private CompensationService compensationService;

    private PaymentFailedEventHandler handler;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        handler = new PaymentFailedEventHandler(
                objectMapper,
                compensationService
        );
    }

    @Test
    void shouldSupportPaymentFailedEvent() {
        assertThat(handler.supports()).isEqualTo(EventType.PAYMENT_FAILED);
    }

    @Test
    void shouldCallCompensationServiceWhenPaymentFailed() throws Exception {

        UUID eventId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        PaymentFailedEvent event = new PaymentFailedEvent(
                paymentId,
                orderId,
                BigDecimal.valueOf(50000)
        );

        EventEnvelope envelope = new EventEnvelope(
                eventId,
                AggregateType.PAYMENT,
                paymentId,
                EventType.PAYMENT_FAILED,
                objectMapper.writeValueAsString(event),
                "test-correlation-id"
        );

        handler.handle(envelope);

        ArgumentCaptor<PaymentFailedEvent> captor =
                ArgumentCaptor.forClass(PaymentFailedEvent.class);

        verify(compensationService)
                .compensatePaymentFailure(captor.capture());

        PaymentFailedEvent capturedEvent = captor.getValue();

        assertThat(capturedEvent.paymentId()).isEqualTo(paymentId);
        assertThat(capturedEvent.orderId()).isEqualTo(orderId);
        assertThat(capturedEvent.amount()).isEqualByComparingTo(BigDecimal.valueOf(50000));
    }
}