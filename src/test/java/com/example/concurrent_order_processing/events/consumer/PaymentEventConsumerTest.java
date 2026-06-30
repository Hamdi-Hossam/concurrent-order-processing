package com.example.concurrent_order_processing.events.consumer;

import com.example.concurrent_order_processing.common.observability.CorrelationIdContext;
import com.example.concurrent_order_processing.events.dispatcher.EventDispatcher;
import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentEventConsumerTest {

    @Mock
    private EventDispatcher dispatcher;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @AfterEach
    void tearDown() {
        CorrelationIdContext.clear();
    }

    @Test
    void shouldSetCorrelationIdAndDispatchEvent() throws Exception {

        PaymentEventConsumer consumer = new PaymentEventConsumer(
                objectMapper,
                dispatcher
        );

        EventEnvelope envelope = new EventEnvelope(
                UUID.randomUUID(),
                AggregateType.ORDER,
                UUID.randomUUID(),
                EventType.ORDER_CREATED,
                "{\"orderId\":\"123\"}",
                "test-correlation-id"
        );

        String message = objectMapper.writeValueAsString(envelope);

        doAnswer(invocation -> {
            assertThat(CorrelationIdContext.getCorrelationId())
                    .isEqualTo("test-correlation-id");

            return null;
        }).when(dispatcher).dispatch(any(EventEnvelope.class));

        consumer.consume(message);

        ArgumentCaptor<EventEnvelope> captor =
                ArgumentCaptor.forClass(EventEnvelope.class);

        verify(dispatcher).dispatch(captor.capture());

        EventEnvelope capturedEnvelope = captor.getValue();

        assertThat(capturedEnvelope.eventId())
                .isEqualTo(envelope.eventId());

        assertThat(capturedEnvelope.eventType())
                .isEqualTo(EventType.ORDER_CREATED);

        assertThat(capturedEnvelope.correlationId())
                .isEqualTo("test-correlation-id");

        assertThat(CorrelationIdContext.getCorrelationId())
                .isNull();
    }

    @Test
    void shouldClearCorrelationIdEvenWhenDispatcherFails() throws Exception {

        PaymentEventConsumer consumer = new PaymentEventConsumer(
                objectMapper,
                dispatcher
        );

        EventEnvelope envelope = new EventEnvelope(
                UUID.randomUUID(),
                AggregateType.ORDER,
                UUID.randomUUID(),
                EventType.ORDER_CREATED,
                "{\"orderId\":\"123\"}",
                "test-correlation-id"
        );

        String message = objectMapper.writeValueAsString(envelope);

        doThrow(new RuntimeException("Dispatcher failed"))
                .when(dispatcher)
                .dispatch(any(EventEnvelope.class));

        assertThrows(
                RuntimeException.class,
                () -> consumer.consume(message)
        );

        assertThat(CorrelationIdContext.getCorrelationId())
                .isNull();
    }
}