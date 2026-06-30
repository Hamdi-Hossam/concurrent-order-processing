package com.example.concurrent_order_processing.audit.dto;

import com.example.concurrent_order_processing.audit.enums.AuditAction;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        String entityType,
        UUID entityId,
        AuditAction action,
        String oldValue,
        String newValue,
        LocalDateTime createdAt
) {
}