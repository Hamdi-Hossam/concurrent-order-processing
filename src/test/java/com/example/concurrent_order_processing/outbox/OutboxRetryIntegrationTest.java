package com.example.concurrent_order_processing.outbox;

import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.producer.KafkaEventPublisher;
import com.example.concurrent_order_processing.outbox.entity.OutboxEvent;
import com.example.concurrent_order_processing.outbox.enums.OutboxStatus;
import com.example.concurrent_order_processing.outbox.repository.OutboxRepository;
import com.example.concurrent_order_processing.outbox.service.OutboxService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

@SpringBootTest
@Testcontainers
class OutboxRetryIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("concurrent_order_processing_test")
                    .withUsername("postgres")
                    .withPassword("postgres");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @MockitoBean
    private KafkaEventPublisher kafkaEventPublisher;

    @Autowired
    private OutboxService outboxService;

    @Autowired
    private OutboxRepository outboxRepository;

    @Test
    void shouldMoveOutboxEventToFailedAfterMaxRetries() {

        OutboxEvent event = new OutboxEvent();

        event.setAggregateType(AggregateType.ORDER);
        event.setAggregateId(UUID.randomUUID());
        event.setEventType(EventType.ORDER_CREATED);
        event.setPayload("{}");
        event.setStatus(OutboxStatus.PENDING);
        event.setRetryCount(2);
        event.setLastError(null);
        event.setNextRetryAt(null);

        OutboxEvent savedEvent = outboxRepository.saveAndFlush(event);

        doThrow(new RuntimeException("Kafka unavailable"))
                .when(kafkaEventPublisher)
                .publish(any(OutboxEvent.class));

        outboxService.publishPendingEvents();

        OutboxEvent updatedEvent = outboxRepository
                .findById(savedEvent.getId())
                .orElseThrow();

        assertThat(updatedEvent.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(updatedEvent.getRetryCount()).isEqualTo(3);
        assertThat(updatedEvent.getLastError()).contains("Kafka unavailable");
        assertThat(updatedEvent.getNextRetryAt()).isNull();
    }

    @Test
    void shouldKeepOutboxEventPendingAndScheduleNextRetryWhenRetriesRemain() {

        OutboxEvent event = new OutboxEvent();

        event.setAggregateType(AggregateType.ORDER);
        event.setAggregateId(UUID.randomUUID());
        event.setEventType(EventType.ORDER_CREATED);
        event.setPayload("{}");
        event.setStatus(OutboxStatus.PENDING);
        event.setRetryCount(0);
        event.setLastError(null);
        event.setNextRetryAt(null);

        OutboxEvent savedEvent = outboxRepository.saveAndFlush(event);

        doThrow(new RuntimeException("Kafka unavailable"))
                .when(kafkaEventPublisher)
                .publish(any(OutboxEvent.class));

        outboxService.publishPendingEvents();

        OutboxEvent updatedEvent = outboxRepository
                .findById(savedEvent.getId())
                .orElseThrow();

        assertThat(updatedEvent.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(updatedEvent.getRetryCount()).isEqualTo(1);
        assertThat(updatedEvent.getLastError()).contains("Kafka unavailable");
        assertThat(updatedEvent.getNextRetryAt()).isNotNull();
    }

    @Test
    void shouldMarkOutboxEventAsPublishedWhenKafkaPublishSucceeds() {

        OutboxEvent event = new OutboxEvent();

        event.setAggregateType(AggregateType.ORDER);
        event.setAggregateId(UUID.randomUUID());
        event.setEventType(EventType.ORDER_CREATED);
        event.setPayload("{}");
        event.setStatus(OutboxStatus.PENDING);
        event.setRetryCount(1);
        event.setLastError("Previous failure");
        event.setNextRetryAt(null);

        OutboxEvent savedEvent = outboxRepository.saveAndFlush(event);

        outboxService.publishPendingEvents();

        OutboxEvent updatedEvent = outboxRepository
                .findById(savedEvent.getId())
                .orElseThrow();

        assertThat(updatedEvent.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(updatedEvent.getRetryCount()).isEqualTo(1);
        assertThat(updatedEvent.getLastError()).isNull();
        assertThat(updatedEvent.getNextRetryAt()).isNull();
    }
}