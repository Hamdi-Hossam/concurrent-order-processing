package com.example.concurrent_order_processing.product.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductResponse(
        UUID id,
        String name,
        String description,
        BigDecimal price,
        Boolean active,
        Integer availableQuantity,
        Integer reservedQuantity
) {
}