package com.example.concurrent_order_processing.events.producer;

import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.outbox.entity.OutboxEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaEventPublisherTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Mock
    private SendResult<String, String> sendResult;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldPublishOutboxEventToKafkaWithEnvelope() throws Exception {

        KafkaEventPublisher publisher = new KafkaEventPublisher(
                kafkaTemplate,
                objectMapper
        );

        UUID eventId = UUID.randomUUID();
        UUID aggregateId = UUID.randomUUID();

        OutboxEvent event = new OutboxEvent();

        ReflectionTestUtils.setField(event, "id", eventId);

        event.setAggregateType(AggregateType.ORDER);
        event.setAggregateId(aggregateId);
        event.setEventType(EventType.ORDER_CREATED);
        event.setPayload("{\"orderId\":\"" + aggregateId + "\"}");
        event.setCorrelationId("test-correlation-id");

        when(kafkaTemplate.send(
                eq("order-events"),
                eq(aggregateId.toString()),
                anyString()
        )).thenReturn(CompletableFuture.completedFuture(sendResult));

        publisher.publish(event);

        ArgumentCaptor<String> messageCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(kafkaTemplate).send(
                eq("order-events"),
                eq(aggregateId.toString()),
                messageCaptor.capture()
        );

        String message = messageCaptor.getValue();

        EventEnvelope envelope = objectMapper.readValue(
                message,
                EventEnvelope.class
        );

        assertThat(envelope.eventId()).isEqualTo(eventId);
        assertThat(envelope.aggregateType()).isEqualTo(AggregateType.ORDER);
        assertThat(envelope.aggregateId()).isEqualTo(aggregateId);
        assertThat(envelope.eventType()).isEqualTo(EventType.ORDER_CREATED);
        assertThat(envelope.payload()).contains(aggregateId.toString());
        assertThat(envelope.correlationId()).isEqualTo("test-correlation-id");
    }

    @Test
    void shouldThrowRuntimeExceptionWhenKafkaPublishFails() {

        KafkaEventPublisher publisher = new KafkaEventPublisher(
                kafkaTemplate,
                objectMapper
        );

        UUID eventId = UUID.randomUUID();
        UUID aggregateId = UUID.randomUUID();

        OutboxEvent event = new OutboxEvent();

        ReflectionTestUtils.setField(event, "id", eventId);

        event.setAggregateType(AggregateType.ORDER);
        event.setAggregateId(aggregateId);
        event.setEventType(EventType.ORDER_CREATED);
        event.setPayload("{\"orderId\":\"" + aggregateId + "\"}");
        event.setCorrelationId("test-correlation-id");

        CompletableFuture<SendResult<String, String>> failedFuture =
                new CompletableFuture<>();

        failedFuture.completeExceptionally(
                new RuntimeException("Kafka unavailable")
        );

        when(kafkaTemplate.send(
                eq("order-events"),
                eq(aggregateId.toString()),
                anyString()
        )).thenReturn(failedFuture);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> publisher.publish(event)
        );

        assertThat(exception.getMessage())
                .contains("Failed to publish Kafka event");
    }
}