package com.example.concurrent_order_processing.events.consumer;

import com.example.concurrent_order_processing.common.observability.CorrelationIdContext;
import com.example.concurrent_order_processing.events.dispatcher.EventDispatcher;
import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final ObjectMapper objectMapper;
    private final EventDispatcher dispatcher;

    @KafkaListener(topics = "order-events", groupId = "payment-service")
    public void consume(String message) throws Exception {

        EventEnvelope envelope = objectMapper.readValue(
                message,
                EventEnvelope.class
        );

        CorrelationIdContext.setCorrelationId(envelope.correlationId());

        try {
            log.info("Received kafka event: {}", envelope.eventType());
            dispatcher.dispatch(envelope);
        } finally {
            CorrelationIdContext.clear();
        }
    }
}