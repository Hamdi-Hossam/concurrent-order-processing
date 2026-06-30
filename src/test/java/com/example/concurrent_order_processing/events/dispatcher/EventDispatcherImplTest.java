package com.example.concurrent_order_processing.events.dispatcher;

import com.example.concurrent_order_processing.events.handler.EventHandler;
import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.processedevent.service.ProcessedEventService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventDispatcherImplTest {

    @Mock
    private ProcessedEventService processedEventService;

    @Mock
    private EventHandler eventHandler;

    private EventDispatcherImpl eventDispatcher;

    @BeforeEach
    void setUp() {

        when(eventHandler.supports())
                .thenReturn(EventType.ORDER_CREATED);

        eventDispatcher = new EventDispatcherImpl(
                List.of(eventHandler),
                processedEventService
        );
    }

    @Test
    void shouldHandleEventWhenEventIsProcessedForFirstTime() {

        EventEnvelope envelope = createEnvelope();

        when(processedEventService.tryMarkAsProcessed(envelope.eventId()))
                .thenReturn(true);

        eventDispatcher.dispatch(envelope);

        verify(processedEventService)
                .tryMarkAsProcessed(envelope.eventId());

        verify(eventHandler)
                .handle(envelope);
    }

    @Test
    void shouldIgnoreEventWhenItWasAlreadyProcessed() {

        EventEnvelope envelope = createEnvelope();

        when(processedEventService.tryMarkAsProcessed(envelope.eventId()))
                .thenReturn(false);

        eventDispatcher.dispatch(envelope);

        verify(processedEventService)
                .tryMarkAsProcessed(envelope.eventId());

        verify(eventHandler, never())
                .handle(any(EventEnvelope.class));
    }

    @Test
    void shouldThrowExceptionWhenEventTypeIsUnsupported() {

        EventEnvelope envelope = new EventEnvelope(
                UUID.randomUUID(),
                AggregateType.PAYMENT,
                UUID.randomUUID(),
                EventType.PAYMENT_FAILED,
                "{}",
                "test-correlation-id"
        );

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> eventDispatcher.dispatch(envelope)
        );

        verify(processedEventService, never())
                .tryMarkAsProcessed(any(UUID.class));

        verify(eventHandler, never())
                .handle(any(EventEnvelope.class));
    }

    private EventEnvelope createEnvelope() {

        return new EventEnvelope(
                UUID.randomUUID(),
                AggregateType.ORDER,
                UUID.randomUUID(),
                EventType.ORDER_CREATED,
                "{}",
                "test-correlation-id"
        );
    }
}