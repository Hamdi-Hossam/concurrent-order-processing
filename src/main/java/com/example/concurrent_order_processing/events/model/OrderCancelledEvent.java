package com.example.concurrent_order_processing.events.model;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderCancelledEvent (
    UUID orderId,
    UUID userId,
    BigDecimal amount
){}
