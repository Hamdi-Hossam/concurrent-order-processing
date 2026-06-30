package com.example.concurrent_order_processing.audit.service;

import com.example.concurrent_order_processing.audit.enums.AuditAction;

import java.util.UUID;

public interface AuditLogService {

    void record(
            String entityType,
            UUID entityId,
            AuditAction action,
            String oldValue,
            String newValue
    );
}