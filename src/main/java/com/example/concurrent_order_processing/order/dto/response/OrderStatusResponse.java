package com.example.concurrent_order_processing.order.dto.response;

import com.example.concurrent_order_processing.order.enums.OrderStatus;

import java.util.UUID;

public record OrderStatusResponse(
        UUID orderId,
        OrderStatus status
) {
}