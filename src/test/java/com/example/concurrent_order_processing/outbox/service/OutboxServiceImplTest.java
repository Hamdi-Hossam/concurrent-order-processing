package com.example.concurrent_order_processing.outbox.service;

import com.example.concurrent_order_processing.common.observability.CorrelationIdContext;
import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.outbox.entity.OutboxEvent;
import com.example.concurrent_order_processing.outbox.enums.OutboxStatus;
import com.example.concurrent_order_processing.outbox.repository.OutboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OutboxServiceImplTest {

    @Mock
    private OutboxRepository outboxRepository;


    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private OutboxServiceImpl outboxService;

    @AfterEach
    void tearDown() {
        CorrelationIdContext.clear();
    }

    @Test
    void shouldSaveOutboxEventAsPendingWithCorrelationId() {

        UUID aggregateId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        CorrelationIdContext.setCorrelationId("test-correlation-id");

        TestPayload payload = new TestPayload(
                aggregateId,
                userId,
                BigDecimal.valueOf(50000)
        );

        outboxService.saveEvent(
                AggregateType.ORDER,
                aggregateId,
                EventType.ORDER_CREATED,
                payload
        );

        ArgumentCaptor<OutboxEvent> captor =
                ArgumentCaptor.forClass(OutboxEvent.class);

        verify(outboxRepository)
                .save(captor.capture());

        OutboxEvent savedEvent = captor.getValue();

        assertThat(savedEvent.getAggregateType())
                .isEqualTo(AggregateType.ORDER);

        assertThat(savedEvent.getAggregateId())
                .isEqualTo(aggregateId);

        assertThat(savedEvent.getEventType())
                .isEqualTo(EventType.ORDER_CREATED);

        assertThat(savedEvent.getStatus())
                .isEqualTo(OutboxStatus.PENDING);

        assertThat(savedEvent.getPayload())
                .contains(aggregateId.toString());

        assertThat(savedEvent.getPayload())
                .contains(userId.toString());

        assertThat(savedEvent.getCorrelationId())
                .isEqualTo("test-correlation-id");
    }

    @Test
    void shouldThrowExceptionAndNotSaveEventWhenPayloadSerializationFails()
            throws Exception {

        UUID aggregateId = UUID.randomUUID();

        Object badPayload = new Object();

        doThrow(new RuntimeException("Serialization failed"))
                .when(objectMapper)
                .writeValueAsString(badPayload);

        assertThrows(
                RuntimeException.class,
                () -> outboxService.saveEvent(
                        AggregateType.ORDER,
                        aggregateId,
                        EventType.ORDER_CREATED,
                        badPayload
                )
        );

        verify(outboxRepository, never())
                .save(any(OutboxEvent.class));
    }

    private record TestPayload(
            UUID orderId,
            UUID userId,
            BigDecimal amount
    ) {
    }
}