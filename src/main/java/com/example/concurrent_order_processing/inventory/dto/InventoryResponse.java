package com.example.concurrent_order_processing.inventory.dto;

import java.util.UUID;

public record InventoryResponse(
        UUID productId,
        String productName,
        Integer availableQuantity,
        Integer reservedQuantity
) {
}