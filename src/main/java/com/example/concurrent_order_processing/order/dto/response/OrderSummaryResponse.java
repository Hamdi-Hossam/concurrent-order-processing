package com.example.concurrent_order_processing.order.dto.response;

import com.example.concurrent_order_processing.order.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderSummaryResponse(

        UUID id,

        UUID userId,

        OrderStatus status,

        BigDecimal totalAmount,

        LocalDateTime createdAt

) {
}