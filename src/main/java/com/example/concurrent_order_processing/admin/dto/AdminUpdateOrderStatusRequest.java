package com.example.concurrent_order_processing.admin.dto;

import com.example.concurrent_order_processing.order.enums.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record AdminUpdateOrderStatusRequest(
        @NotNull(message = "Order status is required")
        OrderStatus status
) {
}