package com.example.concurrent_order_processing.events.model;

public enum EventType {
    ORDER_CREATED,
    PAYMENT_COMPLETED,
    PAYMENT_FAILED,
    ORDER_CANCELLED,
    INVENTORY_RESERVED,
    INVENTORY_RELEASED
}
