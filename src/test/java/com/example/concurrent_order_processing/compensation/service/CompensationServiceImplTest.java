package com.example.concurrent_order_processing.compensation.service;

import com.example.concurrent_order_processing.events.model.PaymentFailedEvent;
import com.example.concurrent_order_processing.inventory.service.InventoryService;
import com.example.concurrent_order_processing.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.Mockito.inOrder;

@ExtendWith(MockitoExtension.class)
class CompensationServiceImplTest {

    @Mock
    private InventoryService inventoryService;

    @Mock
    private OrderService orderService;

    private CompensationServiceImpl compensationService;

    @BeforeEach
    void setUp() {
        compensationService = new CompensationServiceImpl(
                inventoryService,
                orderService
        );
    }

    @Test
    void shouldReleaseInventoryThenCancelOrderWhenPaymentFails() {

        UUID paymentId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();

        PaymentFailedEvent event = new PaymentFailedEvent(
                paymentId,
                orderId,
                BigDecimal.valueOf(50000)
        );

        compensationService.compensatePaymentFailure(event);

        InOrder inOrder = inOrder(inventoryService, orderService);

        inOrder.verify(inventoryService)
                .releaseReservationForOrder(orderId);

        inOrder.verify(orderService)
                .cancelOrder(orderId);
    }
}