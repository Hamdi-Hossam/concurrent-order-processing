package com.example.concurrent_order_processing.notification.service;

import com.example.concurrent_order_processing.notification.dto.NotificationResponse;
import com.example.concurrent_order_processing.notification.enums.NotificationType;

import java.util.List;
import java.util.UUID;

public interface NotificationService {

    void createNotification(
            UUID userId,
            NotificationType type,
            String message
    );

    List<NotificationResponse> getUserNotifications(UUID userId);

    void markAsRead(UUID notificationId);

    void markAsRead(UUID notificationId, UUID userId);

    void createNotificationForAdmins(NotificationType type, String message);
}