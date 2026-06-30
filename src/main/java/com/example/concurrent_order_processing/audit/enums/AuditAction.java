package com.example.concurrent_order_processing.audit.enums;

public enum AuditAction {
    CREATE_PRODUCT,
    UPDATE_PRODUCT,
    ACTIVATE_PRODUCT,
    DEACTIVATE_PRODUCT,

    RESTOCK_INVENTORY,

    CREATE_ORDER,
    CANCEL_ORDER,
    UPDATE_ORDER_STATUS,

    RETRY_OUTBOX_EVENT,
    RETRY_FAILED_OUTBOX_EVENTS
}