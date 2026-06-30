package com.example.concurrent_order_processing.outbox.service;

import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;

import java.util.UUID;

public interface OutboxService {


    void publishPendingEvents();

    void saveEvent(
            AggregateType aggregateType,
            UUID aggregateId,
            EventType eventType,
            Object payload
    );
}