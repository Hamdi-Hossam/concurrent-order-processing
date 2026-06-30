package com.example.concurrent_order_processing.auth.controller;

import com.example.concurrent_order_processing.auth.dto.AuthResponse;
import com.example.concurrent_order_processing.auth.dto.CurrentUserResponse;
import com.example.concurrent_order_processing.auth.dto.LoginRequest;
import com.example.concurrent_order_processing.auth.dto.RegisterRequest;
import com.example.concurrent_order_processing.auth.service.AuthService;
import com.example.concurrent_order_processing.user.entity.User;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String ADMIN_SETUP_KEY_HEADER =
            "X-Admin-Setup-Key";

    private final AuthService authService;

    @PostMapping("/register-admin")
    public AuthResponse registerAdmin(
            @RequestHeader(ADMIN_SETUP_KEY_HEADER) String setupKey,
            @Valid @RequestBody RegisterRequest request
    ) {
        return authService.registerAdmin(request, setupKey);
    }

    @PostMapping("/register")
    public AuthResponse register(
            @Valid @RequestBody RegisterRequest request
    ) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(
            @Valid @RequestBody LoginRequest request
    ) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public CurrentUserResponse getCurrentUser(
            @AuthenticationPrincipal User currentUser
    ) {
        return toCurrentUserResponse(currentUser);
    }

    private CurrentUserResponse toCurrentUserResponse(User user) {
        return new CurrentUserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole()
        );
    }
}