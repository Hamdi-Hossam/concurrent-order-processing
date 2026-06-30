package com.example.concurrent_order_processing.order.enums;

public enum OrderStatus {

    PAYMENT_PENDING,

    PAID,

    PROCESSING,

    SHIPPED,

    DELIVERED,

    CANCELLED;

    public boolean canBeCancelled() {
        return switch (this) {
            case  PAYMENT_PENDING -> true;
            default -> false;
        };
    }
}