package com.example.concurrent_order_processing.events.dispatcher;

import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.handler.EventHandler;
import com.example.concurrent_order_processing.processedevent.service.ProcessedEventService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
public class EventDispatcherImpl implements EventDispatcher {

    private final Map<EventType, EventHandler> handlers;

    private final ProcessedEventService processedEventService;

    public EventDispatcherImpl(List<EventHandler> eventHandlers, ProcessedEventService processedEventService) {

        this.handlers = eventHandlers.stream()
                .collect(Collectors.toMap(
                        EventHandler::supports,
                        Function.identity()
                ));
        this.processedEventService = processedEventService;
    }

    @Override
    @Transactional
    public void dispatch(EventEnvelope envelope) {

        EventHandler handler = handlers.get(envelope.eventType());

        if (handler == null) {
            throw new IllegalArgumentException(
                    "Unsupported event type: " + envelope.eventType()
            );
        }

        boolean firstTimeProcessing =
                processedEventService.tryMarkAsProcessed(envelope.eventId());

        if (!firstTimeProcessing) {
            log.info("Duplicate event ignored: {}", envelope.eventId());
            return;
        }

        handler.handle(envelope);
    }

}
