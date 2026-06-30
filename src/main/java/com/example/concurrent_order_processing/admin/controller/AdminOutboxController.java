package com.example.concurrent_order_processing.admin.controller;

import com.example.concurrent_order_processing.admin.dto.FailedOutboxEventResponse;
import com.example.concurrent_order_processing.admin.dto.OutboxEventDetailsResponse;
import com.example.concurrent_order_processing.admin.dto.RequeueOutboxEventsResponse;
import com.example.concurrent_order_processing.admin.dto.RetryOutboxEventResponse;
import com.example.concurrent_order_processing.admin.service.AdminOutboxService;
import com.example.concurrent_order_processing.audit.annotation.Auditable;
import com.example.concurrent_order_processing.audit.enums.AuditAction;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/outbox-events")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminOutboxController {

    private static final String DEFAULT_FAILED_EVENTS_LIMIT = "20";

    private final AdminOutboxService adminOutboxService;

    @GetMapping("/failed")
    public List<FailedOutboxEventResponse> getFailedOutboxEvents(
            @RequestParam(defaultValue = DEFAULT_FAILED_EVENTS_LIMIT)
            int limit
    ) {
        return adminOutboxService.getFailedOutboxEvents(limit);
    }

    @GetMapping("/{eventId}")
    public OutboxEventDetailsResponse getOutboxEventDetails(
            @PathVariable UUID eventId
    ) {
        return adminOutboxService.getOutboxEventDetails(eventId);
    }

    @Auditable(
            entityType = "OUTBOX_EVENT",
            action = AuditAction.RETRY_OUTBOX_EVENT,
            entityId = "#eventId",
            newValue = "'Retried outbox event'"
    )
    @PatchMapping("/{eventId}/retry")
    public RetryOutboxEventResponse retryOutboxEvent(
            @PathVariable UUID eventId
    ) {
        return adminOutboxService.retryOutboxEvent(eventId);
    }

    @Auditable(
            entityType = "OUTBOX_EVENT",
            action = AuditAction.RETRY_FAILED_OUTBOX_EVENTS,
            entityId = "T(java.util.UUID).fromString('00000000-0000-0000-0000-000000000000')",
            newValue = "'Retried all failed outbox events'"
    )
    @PatchMapping("/retry-failed")
    public RequeueOutboxEventsResponse requeueFailedOutboxEvents() {
        return adminOutboxService.requeueFailedOutboxEvents();
    }
}