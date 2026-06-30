package com.example.concurrent_order_processing.compensation.service;

import com.example.concurrent_order_processing.events.model.PaymentFailedEvent;
import com.example.concurrent_order_processing.inventory.service.InventoryService;
import com.example.concurrent_order_processing.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class CompensationServiceImpl implements CompensationService {
    private final InventoryService inventoryService;
    private final OrderService orderService;

    @Override
    public void compensatePaymentFailure(PaymentFailedEvent event) {

        inventoryService.releaseReservationForOrder(event.orderId());

        orderService.cancelOrder(event.orderId());
    }
}