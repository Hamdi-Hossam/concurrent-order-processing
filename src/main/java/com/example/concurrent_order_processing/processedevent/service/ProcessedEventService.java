package com.example.concurrent_order_processing.processedevent.service;

import java.util.UUID;

public interface ProcessedEventService {

    boolean tryMarkAsProcessed(UUID eventId);
}