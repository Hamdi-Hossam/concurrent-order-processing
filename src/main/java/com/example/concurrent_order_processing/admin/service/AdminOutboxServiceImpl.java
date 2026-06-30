package com.example.concurrent_order_processing.admin.service;

import com.example.concurrent_order_processing.admin.dto.FailedOutboxEventResponse;
import com.example.concurrent_order_processing.admin.dto.OutboxEventDetailsResponse;
import com.example.concurrent_order_processing.admin.dto.RequeueOutboxEventsResponse;
import com.example.concurrent_order_processing.admin.dto.RetryOutboxEventResponse;
import com.example.concurrent_order_processing.common.exception.BusinessRuleException;
import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.outbox.entity.OutboxEvent;
import com.example.concurrent_order_processing.outbox.enums.OutboxStatus;
import com.example.concurrent_order_processing.outbox.repository.OutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminOutboxServiceImpl implements AdminOutboxService {

    private static final int MIN_FAILED_EVENTS_LIMIT = 1;
    private static final int MAX_FAILED_EVENTS_LIMIT = 100;

    private final OutboxRepository outboxRepository;

    @Override
    @Transactional
    public RequeueOutboxEventsResponse requeueFailedOutboxEvents() {
        int requeuedEvents = outboxRepository.requeueFailedEvents(
                OutboxStatus.FAILED,
                OutboxStatus.PENDING,
                LocalDateTime.now()
        );

        return new RequeueOutboxEventsResponse(requeuedEvents);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FailedOutboxEventResponse> getFailedOutboxEvents(int limit) {
        int safeLimit = resolveSafeLimit(limit);

        return outboxRepository
                .findByStatusOrderByCreatedAtDesc(
                        OutboxStatus.FAILED,
                        PageRequest.of(0, safeLimit)
                )
                .stream()
                .map(this::toFailedOutboxEventResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public OutboxEventDetailsResponse getOutboxEventDetails(UUID eventId) {
        OutboxEvent event = findOutboxEventById(eventId);

        return toOutboxEventDetailsResponse(event);
    }

    @Override
    @Transactional
    public RetryOutboxEventResponse retryOutboxEvent(UUID eventId) {
        OutboxEvent event = findOutboxEventById(eventId);

        validateEventCanBeRetried(event);

        resetEventForRetry(event);

        return new RetryOutboxEventResponse(
                event.getId(),
                event.getStatus().name()
        );
    }

    private OutboxEvent findOutboxEventById(UUID eventId) {
        return outboxRepository.findById(eventId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Outbox event not found"));
    }

    private int resolveSafeLimit(int limit) {
        return Math.max(
                MIN_FAILED_EVENTS_LIMIT,
                Math.min(limit, MAX_FAILED_EVENTS_LIMIT)
        );
    }

    private void validateEventCanBeRetried(OutboxEvent event) {
        if (event.getStatus() != OutboxStatus.FAILED) {
            throw new BusinessRuleException(
                    "Only FAILED outbox events can be retried"
            );
        }
    }

    private void resetEventForRetry(OutboxEvent event) {
        event.setStatus(OutboxStatus.PENDING);
        event.setRetryCount(0);
        event.setLastError(null);
        event.setNextRetryAt(null);
    }

    private FailedOutboxEventResponse toFailedOutboxEventResponse(
            OutboxEvent event
    ) {
        return new FailedOutboxEventResponse(
                event.getId(),
                event.getAggregateType(),
                event.getAggregateId(),
                event.getEventType(),
                event.getRetryCount(),
                event.getLastError(),
                event.getNextRetryAt(),
                event.getCorrelationId(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }

    private OutboxEventDetailsResponse toOutboxEventDetailsResponse(
            OutboxEvent event
    ) {
        return new OutboxEventDetailsResponse(
                event.getId(),
                event.getAggregateType(),
                event.getAggregateId(),
                event.getEventType(),
                event.getStatus(),
                event.getPayload(),
                event.getRetryCount(),
                event.getLastError(),
                event.getNextRetryAt(),
                event.getCorrelationId(),
                event.getCreatedAt(),
                event.getUpdatedAt()
        );
    }
}