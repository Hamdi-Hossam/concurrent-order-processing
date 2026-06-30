package com.example.concurrent_order_processing.events.handler;

import com.example.concurrent_order_processing.compensation.service.CompensationService;
import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.PaymentFailedEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PaymentFailedEventHandler implements EventHandler {

    private final ObjectMapper objectMapper;
    private final CompensationService compensationService;

    @Override
    public EventType supports() {
        return EventType.PAYMENT_FAILED;
    }

    @Override
    public void handle(EventEnvelope envelope) {
        try {
            PaymentFailedEvent event =
                    objectMapper.readValue(
                            envelope.payload(),
                            PaymentFailedEvent.class
                    );

            compensationService.compensatePaymentFailure(event);

        } catch (JsonProcessingException ex) {
            throw new RuntimeException(
                    "Failed to parse PAYMENT_FAILED event",
                    ex
            );
        }
    }
}