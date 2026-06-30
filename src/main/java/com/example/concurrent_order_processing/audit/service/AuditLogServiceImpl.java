package com.example.concurrent_order_processing.audit.service;

import com.example.concurrent_order_processing.audit.entity.AuditLog;
import com.example.concurrent_order_processing.audit.enums.AuditAction;
import com.example.concurrent_order_processing.audit.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
            String entityType,
            UUID entityId,
            AuditAction action,
            String oldValue,
            String newValue
    ) {
        try {
            AuditLog auditLog = createAuditLog(
                    entityType,
                    entityId,
                    action,
                    oldValue,
                    newValue
            );

            auditLogRepository.save(auditLog);

        } catch (Exception ex) {
            log.warn(
                    "Failed to write audit log. entityType={}, entityId={}, action={}",
                    entityType,
                    entityId,
                    action,
                    ex
            );
        }
    }

    private AuditLog createAuditLog(
            String entityType,
            UUID entityId,
            AuditAction action,
            String oldValue,
            String newValue
    ) {
        AuditLog auditLog = new AuditLog();

        auditLog.setEntityType(entityType);
        auditLog.setEntityId(entityId);
        auditLog.setAction(action);
        auditLog.setOldValue(oldValue);
        auditLog.setNewValue(newValue);

        return auditLog;
    }
}