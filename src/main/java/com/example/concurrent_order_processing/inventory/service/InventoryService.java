package com.example.concurrent_order_processing.inventory.service;

import com.example.concurrent_order_processing.inventory.dto.InventoryResponse;
import com.example.concurrent_order_processing.inventory.dto.LowStockResponse;
import com.example.concurrent_order_processing.inventory.entity.Inventory;

import java.util.List;
import java.util.UUID;

public interface InventoryService {

    void releaseReservationForOrder(UUID orderId);

    void releaseReservationForOrder(UUID orderId, UUID userId);

    List<LowStockResponse> getLowStockItems(Integer threshold);

    InventoryResponse restockProduct(UUID productId, Integer quantity);

    void consumeReservationForOrder(UUID orderId);


}