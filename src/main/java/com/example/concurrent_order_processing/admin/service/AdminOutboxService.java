package com.example.concurrent_order_processing.admin.service;

import com.example.concurrent_order_processing.admin.dto.FailedOutboxEventResponse;
import com.example.concurrent_order_processing.admin.dto.OutboxEventDetailsResponse;
import com.example.concurrent_order_processing.admin.dto.RequeueOutboxEventsResponse;
import com.example.concurrent_order_processing.admin.dto.RetryOutboxEventResponse;

import java.util.List;
import java.util.UUID;

public interface AdminOutboxService {

    RequeueOutboxEventsResponse requeueFailedOutboxEvents();

    List<FailedOutboxEventResponse> getFailedOutboxEvents(int limit);

    OutboxEventDetailsResponse getOutboxEventDetails(UUID eventId);

    RetryOutboxEventResponse retryOutboxEvent(UUID eventId);

}