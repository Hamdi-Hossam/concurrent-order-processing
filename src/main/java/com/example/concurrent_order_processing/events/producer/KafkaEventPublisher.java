package com.example.concurrent_order_processing.events.producer;

import com.example.concurrent_order_processing.events.model.EventEnvelope;
import com.example.concurrent_order_processing.outbox.entity.OutboxEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;


@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventPublisher {

    private static final String ORDER_EVENTS_TOPIC = "order-events";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void publish(OutboxEvent event) {
        log.info(
                "Kafka event published. topic={}, eventType={}, aggregateId={}",
                ORDER_EVENTS_TOPIC,
                event.getEventType(),
                event.getAggregateId()
        );

        EventEnvelope envelope =
                new EventEnvelope(
                        event.getId(),
                        event.getAggregateType(),
                        event.getAggregateId(),
                        event.getEventType(),
                        event.getPayload(),
                        event.getCorrelationId()
                );

        try {
            String json =
                    objectMapper.writeValueAsString(envelope);
            kafkaTemplate.send(
                    ORDER_EVENTS_TOPIC,
                    event.getAggregateId().toString(),
                    json
            ).get(5, TimeUnit.SECONDS);;
        }catch(Exception ex){
            throw new RuntimeException("Failed to publish Kafka event", ex);
        }
    }

}
