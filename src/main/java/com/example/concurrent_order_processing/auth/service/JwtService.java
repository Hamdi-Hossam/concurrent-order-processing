package com.example.concurrent_order_processing.auth.service;

import com.example.concurrent_order_processing.user.entity.User;

public interface JwtService {

    String generateToken(User user);

    String extractUserId(String token);

    boolean isTokenValid(String token);
}