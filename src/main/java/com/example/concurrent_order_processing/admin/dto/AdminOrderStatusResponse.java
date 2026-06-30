package com.example.concurrent_order_processing.admin.dto;

import com.example.concurrent_order_processing.order.enums.OrderStatus;

import java.util.UUID;

public record AdminOrderStatusResponse(
        UUID orderId,
        OrderStatus status
) {
}