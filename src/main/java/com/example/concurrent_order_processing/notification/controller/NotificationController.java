package com.example.concurrent_order_processing.notification.controller;

import com.example.concurrent_order_processing.notification.dto.NotificationResponse;
import com.example.concurrent_order_processing.notification.service.NotificationService;
import com.example.concurrent_order_processing.user.entity.User;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/me")
    public List<NotificationResponse> getMyNotifications(
            @AuthenticationPrincipal User currentUser
    ) {
        return notificationService.getUserNotifications(
                currentUserId(currentUser)
        );
    }

    @PatchMapping("/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAsRead(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID notificationId
    ) {
        notificationService.markAsRead(
                notificationId,
                currentUserId(currentUser)
        );
    }

    private UUID currentUserId(User user) {
        return user.getId();
    }
}