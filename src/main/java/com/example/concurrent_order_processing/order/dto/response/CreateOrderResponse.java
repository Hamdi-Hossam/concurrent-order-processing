package com.example.concurrent_order_processing.order.dto.response;

import java.util.UUID;

public record CreateOrderResponse(
        UUID orderId
) {
}