package com.example.concurrent_order_processing.admin.dto;

import java.util.UUID;

public record RetryOutboxEventResponse(
        UUID eventId,
        String status
) {
}