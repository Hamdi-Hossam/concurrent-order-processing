package com.example.concurrent_order_processing.events.handler;

import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.OrderCreatedEvent;
import com.example.concurrent_order_processing.payment.service.PaymentService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreatedEventHandler
        implements EventHandler {

    private final ObjectMapper objectMapper;

    private final PaymentService paymentService;

    @Override
    public EventType supports() {
        return EventType.ORDER_CREATED;
    }

    @Override
    public void handle(EventEnvelope envelope) {

        try {
            log.info("Handling ORDER_CREATED event");
            OrderCreatedEvent event =
                    objectMapper.readValue(
                            envelope.payload(),
                            OrderCreatedEvent.class
                    );
            log.info("Calling processPayment for orderId = {}", event.orderId());

            paymentService.processPayment(event);

        } catch (JsonProcessingException ex) {

            throw new RuntimeException(ex);

        }

    }

}
