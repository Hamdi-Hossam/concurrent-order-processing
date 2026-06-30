package com.example.concurrent_order_processing.auth.dto;

import com.example.concurrent_order_processing.user.enums.UserRole;

import java.util.UUID;

public record CurrentUserResponse(
        UUID id,
        String name,
        String email,
        UserRole role
) {
}