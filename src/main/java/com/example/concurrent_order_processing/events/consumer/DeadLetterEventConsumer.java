package com.example.concurrent_order_processing.events.consumer;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DeadLetterEventConsumer {

    @KafkaListener(
            topics = "order-events.DLT",
            groupId = "dead-letter-monitor"
    )
    public void consume(ConsumerRecord<String, String> record) {

        log.error("""
                
                Event moved to DLT
                topic: {}
                partition: {}
                offset: {}
                key: {}
                payload: {}
                """,
                record.topic(),
                record.partition(),
                record.offset(),
                record.key(),
                record.value()
        );
    }
}