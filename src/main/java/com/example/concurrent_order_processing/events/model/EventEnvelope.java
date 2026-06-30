package com.example.concurrent_order_processing.events.model;

import java.util.UUID;

public record EventEnvelope(
        UUID eventId,
        AggregateType aggregateType,
        UUID aggregateId,
        EventType eventType,
        String payload,
        String correlationId
) {
}
