package com.example.concurrent_order_processing.admin.dto;

public record RequeueOutboxEventsResponse(
        int requeuedEvents
) {
}