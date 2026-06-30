package com.example.concurrent_order_processing.notification.entity;

import com.example.concurrent_order_processing.common.entity.BaseEntity;
import com.example.concurrent_order_processing.notification.enums.NotificationStatus;
import com.example.concurrent_order_processing.notification.enums.NotificationType;
import com.example.concurrent_order_processing.user.entity.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "notifications")
public class Notification extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationStatus status;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;
}