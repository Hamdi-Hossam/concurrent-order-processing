package com.example.concurrent_order_processing.order.service;

import java.util.UUID;

public interface OrderCancellationService {

    void cancelOrder(UUID orderId);

    void cancelOrder(UUID orderId, UUID userId);
}