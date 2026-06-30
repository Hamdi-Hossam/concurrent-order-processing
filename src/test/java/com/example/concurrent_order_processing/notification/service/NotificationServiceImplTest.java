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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    private NotificationServiceImpl notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationServiceImpl(
                notificationRepository,
                userRepository
        );
    }

    @Test
    void shouldCreateNotificationWithSentStatus() {

        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setName("Test User");
        user.setEmail("user@test.com");
        user.setPassword("password");
        user.setRole(UserRole.CUSTOMER);

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        notificationService.createNotification(
                userId,
                NotificationType.PAYMENT_COMPLETED,
                "Payment completed successfully"
        );

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository)
                .save(captor.capture());

        Notification savedNotification = captor.getValue();

        assertThat(savedNotification.getUser()).isEqualTo(user);
        assertThat(savedNotification.getType())
                .isEqualTo(NotificationType.PAYMENT_COMPLETED);
        assertThat(savedNotification.getStatus())
                .isEqualTo(NotificationStatus.SENT);
        assertThat(savedNotification.getMessage())
                .isEqualTo("Payment completed successfully");
    }

    @Test
    void shouldThrowExceptionWhenUserDoesNotExist() {

        UUID userId = UUID.randomUUID();

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> notificationService.createNotification(
                        userId,
                        NotificationType.PAYMENT_COMPLETED,
                        "Payment completed successfully"
                )
        );

        verify(notificationRepository, never())
                .save(any(Notification.class));
    }

    @Test
    void shouldMarkNotificationAsRead() {

        UUID notificationId = UUID.randomUUID();

        Notification notification = new Notification();
        notification.setType(NotificationType.PAYMENT_COMPLETED);
        notification.setStatus(NotificationStatus.SENT);
        notification.setMessage("Payment completed successfully");

        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.of(notification));

        notificationService.markAsRead(notificationId);

        assertThat(notification.getStatus())
                .isEqualTo(NotificationStatus.READ);
    }

    @Test
    void shouldThrowExceptionWhenNotificationDoesNotExistWhileMarkingAsRead() {

        UUID notificationId = UUID.randomUUID();

        when(notificationRepository.findById(notificationId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> notificationService.markAsRead(notificationId)
        );
    }

    @Test
    void shouldReturnUserNotifications() {

        UUID userId = UUID.randomUUID();

        Notification firstNotification = new Notification();
        firstNotification.setType(NotificationType.PAYMENT_COMPLETED);
        firstNotification.setStatus(NotificationStatus.SENT);
        firstNotification.setMessage("Payment completed successfully");

        Notification secondNotification = new Notification();
        secondNotification.setType(NotificationType.ORDER_CANCELLED);
        secondNotification.setStatus(NotificationStatus.READ);
        secondNotification.setMessage("Your order has been cancelled");

        when(notificationRepository.findByUserIdOrderByCreatedAtDesc(userId))
                .thenReturn(List.of(firstNotification, secondNotification));

        List<NotificationResponse> response =
                notificationService.getUserNotifications(userId);

        assertThat(response).hasSize(2);

        assertThat(response.get(0).type())
                .isEqualTo(NotificationType.PAYMENT_COMPLETED);
        assertThat(response.get(0).status())
                .isEqualTo(NotificationStatus.SENT);
        assertThat(response.get(0).message())
                .isEqualTo("Payment completed successfully");

        assertThat(response.get(1).type())
                .isEqualTo(NotificationType.ORDER_CANCELLED);
        assertThat(response.get(1).status())
                .isEqualTo(NotificationStatus.READ);
        assertThat(response.get(1).message())
                .isEqualTo("Your order has been cancelled");
    }
}