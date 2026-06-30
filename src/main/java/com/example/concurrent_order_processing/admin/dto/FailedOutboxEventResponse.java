package com.example.concurrent_order_processing.admin.dto;

import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;

import java.time.LocalDateTime;
import java.util.UUID;

public record FailedOutboxEventResponse(
        UUID id,
        AggregateType aggregateType,
        UUID aggregateId,
        EventType eventType,
        Integer retryCount,
        String lastError,
        LocalDateTime nextRetryAt,
        String correlationId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}