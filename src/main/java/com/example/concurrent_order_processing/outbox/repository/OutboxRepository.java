package com.example.concurrent_order_processing.outbox.repository;

import com.example.concurrent_order_processing.outbox.entity.OutboxEvent;
import com.example.concurrent_order_processing.outbox.enums.OutboxStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface OutboxRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Query(value = """
        select *
        from outbox_events
        where status = :status
          and (next_retry_at is null or next_retry_at <= :now)
        order by created_at asc
        for update skip locked
        limit :limit
        """, nativeQuery = true)
    List<OutboxEvent> findPublishableEventsForUpdateSkipLocked(
            @Param("status") String status,
            @Param("now") LocalDateTime now,
            @Param("limit") int limit
    );

    @Modifying
    @Query("""
       update OutboxEvent e
       set e.status = :pendingStatus,
           e.retryCount = 0,
           e.lastError = null,
           e.nextRetryAt = null,
           e.updatedAt = :updatedAt
       where e.status = :failedStatus
       """)
    int requeueFailedEvents(
            @Param("failedStatus") OutboxStatus failedStatus,
            @Param("pendingStatus") OutboxStatus pendingStatus,
            @Param("updatedAt") LocalDateTime updatedAt
    );

    List<OutboxEvent> findByStatusOrderByCreatedAtDesc(
            OutboxStatus status,
            Pageable pageable
    );

    long countByStatus(OutboxStatus status);
}
