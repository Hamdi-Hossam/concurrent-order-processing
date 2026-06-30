package com.example.concurrent_order_processing.outbox.service;

import com.example.concurrent_order_processing.common.observability.CorrelationIdContext;
import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.producer.KafkaEventPublisher;
import com.example.concurrent_order_processing.outbox.entity.OutboxEvent;
import com.example.concurrent_order_processing.outbox.enums.OutboxStatus;
import com.example.concurrent_order_processing.outbox.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class OutboxServiceImpl implements OutboxService {

    private static final int MAX_RETRIES = 3;
    private static final int BATCH_SIZE = 100;
    private static final long RETRY_DELAY_SECONDS = 10L;

    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final KafkaEventPublisher kafkaEventPublisher;

    @Override
    public void publishPendingEvents() {
        List<OutboxEvent> pendingEvents = findPublishableEvents();

        for (OutboxEvent event : pendingEvents) {
            publishEvent(event);
        }
    }

    @Override
    public void saveEvent(
            AggregateType aggregateType,
            UUID aggregateId,
            EventType eventType,
            Object payload
    ) {
        OutboxEvent outboxEvent = createOutboxEvent(
                aggregateType,
                aggregateId,
                eventType,
                payload
        );

        outboxRepository.save(outboxEvent);
    }

    private List<OutboxEvent> findPublishableEvents() {
        return outboxRepository.findPublishableEventsForUpdateSkipLocked(
                OutboxStatus.PENDING.name(),
                LocalDateTime.now(),
                BATCH_SIZE
        );
    }

    private void publishEvent(OutboxEvent event) {
        CorrelationIdContext.setCorrelationId(event.getCorrelationId());

        try {
            kafkaEventPublisher.publish(event);

            markAsPublished(event);

            log.info(
                    "Outbox event {} published successfully. eventType={}",
                    event.getId(),
                    event.getEventType()
            );

        } catch (Exception ex) {
            handlePublishFailure(event, ex);

        } finally {
            CorrelationIdContext.clear();
        }
    }

    private void markAsPublished(OutboxEvent event) {
        event.setStatus(OutboxStatus.PUBLISHED);
        event.setLastError(null);
        event.setNextRetryAt(null);

        outboxRepository.save(event);
    }

    private void handlePublishFailure(
            OutboxEvent event,
            Exception ex
    ) {
        int retryCount = currentRetryCount(event) + 1;

        event.setRetryCount(retryCount);
        event.setLastError(ex.getMessage());

        if (retryCount >= MAX_RETRIES) {
            markAsFailed(event, retryCount, ex);
            return;
        }

        scheduleRetry(event, retryCount, ex);
    }

    private int currentRetryCount(OutboxEvent event) {
        return event.getRetryCount() == null
                ? 0
                : event.getRetryCount();
    }

    private void markAsFailed(
            OutboxEvent event,
            int retryCount,
            Exception ex
    ) {
        event.setStatus(OutboxStatus.FAILED);
        event.setNextRetryAt(null);

        outboxRepository.save(event);

        log.error(
                "Outbox event {} moved to FAILED after {} retries",
                event.getId(),
                retryCount,
                ex
        );
    }

    private void scheduleRetry(
            OutboxEvent event,
            int retryCount,
            Exception ex
    ) {
        LocalDateTime nextRetryAt = LocalDateTime.now()
                .plusSeconds(RETRY_DELAY_SECONDS * retryCount);

        event.setNextRetryAt(nextRetryAt);

        outboxRepository.save(event);

        log.warn(
                "Failed to publish outbox event {}. Retry {}/{} scheduled at {}",
                event.getId(),
                retryCount,
                MAX_RETRIES,
                nextRetryAt,
                ex
        );
    }

    private OutboxEvent createOutboxEvent(
            AggregateType aggregateType,
            UUID aggregateId,
            EventType eventType,
            Object payload
    ) {
        OutboxEvent outboxEvent = new OutboxEvent();

        outboxEvent.setAggregateType(aggregateType);
        outboxEvent.setAggregateId(aggregateId);
        outboxEvent.setEventType(eventType);
        outboxEvent.setPayload(serialize(payload));
        outboxEvent.setStatus(OutboxStatus.PENDING);
        outboxEvent.setCorrelationId(
                CorrelationIdContext.getCorrelationId()
        );

        return outboxEvent;
    }

    private String serialize(Object payload) {
        try {
            return objectMapper.writeValueAsString(payload);

        } catch (JsonProcessingException ex) {
            throw new RuntimeException(
                    "Failed to serialize outbox event",
                    ex
            );
        }
    }
}