package com.example.concurrent_order_processing.admin.dto;

import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.outbox.enums.OutboxStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record OutboxEventDetailsResponse(
        UUID id,
        AggregateType aggregateType,
        UUID aggregateId,
        EventType eventType,
        OutboxStatus status,
        String payload,
        Integer retryCount,
        String lastError,
        LocalDateTime nextRetryAt,
        String correlationId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}