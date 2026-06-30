package com.example.concurrent_order_processing.notification.service;

import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.notification.dto.NotificationResponse;
import com.example.concurrent_order_processing.notification.entity.Notification;
import com.example.concurrent_order_processing.notification.enums.NotificationStatus;
import com.example.concurrent_order_processing.notification.enums.NotificationType;
import com.example.concurrent_order_processing.notification.repository.NotificationRepository;
import com.example.concurrent_order_processing.user.entity.User;
import com.example.concurrent_order_processing.user.enums.UserRole;
import com.example.concurrent_order_processing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    @Override
    public void createNotification(
            UUID userId,
            NotificationType type,
            String message
    ) {
        User user = findUserById(userId);

        Notification notification = createNotificationEntity(
                user,
                type,
                message
        );

        notificationRepository.save(notification);
    }

    @Override
    public void createNotificationForAdmins(
            NotificationType type,
            String message
    ) {
        List<User> admins = userRepository.findByRole(UserRole.ADMIN);

        List<Notification> notifications = admins.stream()
                .map(admin -> createNotificationEntity(
                        admin,
                        type,
                        message
                ))
                .toList();

        notificationRepository.saveAll(notifications);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getUserNotifications(UUID userId) {
        return notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toNotificationResponse)
                .toList();
    }

    @Override
    public void markAsRead(UUID notificationId) {
        Notification notification = findNotificationById(notificationId);

        markNotificationAsRead(notification);
    }

    @Override
    public void markAsRead(
            UUID notificationId,
            UUID userId
    ) {
        Notification notification = findNotificationByIdAndUserId(
                notificationId,
                userId
        );

        markNotificationAsRead(notification);
    }

    private User findUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    private Notification findNotificationById(UUID notificationId) {
        return notificationRepository.findById(notificationId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Notification not found"));
    }

    private Notification findNotificationByIdAndUserId(
            UUID notificationId,
            UUID userId
    ) {
        return notificationRepository
                .findByIdAndUser_Id(notificationId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Notification not found"));
    }

    private Notification createNotificationEntity(
            User user,
            NotificationType type,
            String message
    ) {
        Notification notification = new Notification();

        notification.setUser(user);
        notification.setType(type);
        notification.setStatus(NotificationStatus.SENT);
        notification.setMessage(message);

        return notification;
    }

    private void markNotificationAsRead(Notification notification) {
        notification.setStatus(NotificationStatus.READ);
    }

    private NotificationResponse toNotificationResponse(
            Notification notification
    ) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getStatus(),
                notification.getMessage(),
                notification.getCreatedAt()
        );
    }
}