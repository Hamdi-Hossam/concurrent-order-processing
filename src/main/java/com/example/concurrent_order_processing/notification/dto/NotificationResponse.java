package com.example.concurrent_order_processing.notification.dto;

import com.example.concurrent_order_processing.notification.enums.NotificationStatus;
import com.example.concurrent_order_processing.notification.enums.NotificationType;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationResponse(
        UUID id,
        NotificationType type,
        NotificationStatus status,
        String message,
        LocalDateTime createdAt
) {
}