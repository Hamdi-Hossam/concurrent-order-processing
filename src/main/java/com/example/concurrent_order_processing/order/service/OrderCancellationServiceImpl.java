package com.example.concurrent_order_processing.order.service;

import com.example.concurrent_order_processing.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderCancellationServiceImpl implements OrderCancellationService {

    private final InventoryService inventoryService;
    private final OrderService orderService;

    @Override
    @Transactional
    public void cancelOrder(UUID orderId) {

        inventoryService.releaseReservationForOrder(orderId);

        orderService.cancelOrder(orderId);
    }

    @Override
    @Transactional
    public void cancelOrder(UUID orderId, UUID userId) {

        inventoryService.releaseReservationForOrder(orderId, userId);

        orderService.cancelOrder(orderId, userId);
    }
}