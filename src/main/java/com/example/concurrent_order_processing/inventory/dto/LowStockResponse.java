package com.example.concurrent_order_processing.inventory.dto;

import java.util.UUID;

public record LowStockResponse(

        UUID productId,

        String productName,

        Integer availableQuantity,

        Integer reservedQuantity

) {
}
