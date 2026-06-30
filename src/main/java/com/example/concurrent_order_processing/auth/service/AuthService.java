package com.example.concurrent_order_processing.auth.service;

import com.example.concurrent_order_processing.auth.dto.AuthResponse;
import com.example.concurrent_order_processing.auth.dto.LoginRequest;
import com.example.concurrent_order_processing.auth.dto.RegisterRequest;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse registerAdmin(RegisterRequest request, String setupKey);
}