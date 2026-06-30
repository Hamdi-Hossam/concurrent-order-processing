package com.example.concurrent_order_processing.audit.repository;

import com.example.concurrent_order_processing.audit.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
}