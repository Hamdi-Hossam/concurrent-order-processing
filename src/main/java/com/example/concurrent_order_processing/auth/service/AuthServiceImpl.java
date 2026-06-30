package com.example.concurrent_order_processing.auth.service;

import com.example.concurrent_order_processing.auth.dto.AuthResponse;
import com.example.concurrent_order_processing.auth.dto.LoginRequest;
import com.example.concurrent_order_processing.auth.dto.RegisterRequest;
import com.example.concurrent_order_processing.common.exception.BusinessRuleException;
import com.example.concurrent_order_processing.common.exception.InvalidCredentialsException;
import com.example.concurrent_order_processing.user.entity.User;
import com.example.concurrent_order_processing.user.enums.UserRole;
import com.example.concurrent_order_processing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final String INVALID_CREDENTIALS_MESSAGE =
            "Invalid email or password";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${app.admin.setup-key}")
    private String adminSetupKey;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());

        validateEmailIsAvailable(email);

        User savedUser = createUser(
                request,
                email,
                UserRole.CUSTOMER
        );

        return createAuthResponse(savedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(this::invalidCredentials);

        validatePassword(
                request.password(),
                user.getPassword()
        );

        return createAuthResponse(user);
    }

    @Override
    @Transactional
    public AuthResponse registerAdmin(
            RegisterRequest request,
            String setupKey
    ) {
        validateAdminSetupKey(setupKey);
        validateNoAdminExists();

        String email = normalizeEmail(request.email());

        validateEmailIsAvailable(email);

        User savedUser = createUser(
                request,
                email,
                UserRole.ADMIN
        );

        return createAuthResponse(savedUser);
    }

    private User createUser(
            RegisterRequest request,
            String email,
            UserRole role
    ) {
        User user = new User();

        user.setName(normalizeName(request.name()));
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);

        return userRepository.save(user);
    }

    private AuthResponse createAuthResponse(User user) {
        String token = jwtService.generateToken(user);

        return new AuthResponse(
                token,
                user.getId(),
                user.getEmail(),
                user.getRole()
        );
    }

    private void validateEmailIsAvailable(String email) {
        if (userRepository.existsByEmail(email)) {
            throw new BusinessRuleException("Email already exists");
        }
    }

    private void validateAdminSetupKey(String setupKey) {
        if (!adminSetupKey.equals(setupKey)) {
            throw new BusinessRuleException("Invalid admin setup key");
        }
    }

    private void validateNoAdminExists() {
        if (userRepository.existsByRole(UserRole.ADMIN)) {
            throw new BusinessRuleException("Admin user already exists");
        }
    }

    private void validatePassword(
            String rawPassword,
            String encodedPassword
    ) {
        if (!passwordEncoder.matches(rawPassword, encodedPassword)) {
            throw invalidCredentials();
        }
    }

    private InvalidCredentialsException invalidCredentials() {
        return new InvalidCredentialsException(
                INVALID_CREDENTIALS_MESSAGE
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private String normalizeName(String name) {
        return name.trim();
    }
}