package com.example.concurrent_order_processing.common.exception;

import java.time.LocalDateTime;

public record ApiError(
        String message,
        LocalDateTime timestamp
) {
}