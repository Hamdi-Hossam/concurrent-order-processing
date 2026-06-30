package com.example.concurrent_order_processing.processedevent.repository;

import com.example.concurrent_order_processing.processedevent.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, UUID> {

    @Modifying
    @Query(
            value = """
                    insert into processed_events (event_id, processed_at)
                    values (:eventId, CURRENT_TIMESTAMP)
                    on conflict (event_id) do nothing
                    """,
            nativeQuery = true
    )
    int insertIfAbsent(@Param("eventId") UUID eventId);
}