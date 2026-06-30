package com.example.concurrent_order_processing.processedevent.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;


import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "processed_events")
@Getter
@Setter
@NoArgsConstructor
@EntityListeners(AuditingEntityListener.class)
public class ProcessedEvent {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID eventId;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime processedAt;
}
