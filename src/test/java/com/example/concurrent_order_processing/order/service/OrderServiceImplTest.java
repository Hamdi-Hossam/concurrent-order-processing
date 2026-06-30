package com.example.concurrent_order_processing.order.service;

import com.example.concurrent_order_processing.common.exception.InvalidOrderStateException;
import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.OrderCancelledEvent;
import com.example.concurrent_order_processing.order.entity.Order;
import com.example.concurrent_order_processing.order.enums.OrderStatus;
import com.example.concurrent_order_processing.order.repository.OrderRepository;
import com.example.concurrent_order_processing.outbox.service.OutboxService;
import com.example.concurrent_order_processing.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {
    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OutboxService outboxService;

    @InjectMocks
    private OrderServiceImpl orderService;

    @Test
    void shouldMarkOrderAsPaid() {

        UUID orderId = UUID.randomUUID();

        Order order = new Order();
        order.setStatus(OrderStatus.PAYMENT_PENDING);

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        orderService.markAsPaid(orderId);

        assertThat(order.getStatus())
                .isEqualTo(OrderStatus.PAID);
    }

    @Test
    void shouldThrowExceptionWhenOrderDoesNotExistWhileMarkingAsPaid() {

        UUID orderId = UUID.randomUUID();

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.markAsPaid(orderId)
        );
    }

    @Test
    void shouldNotMarkCancelledOrderAsPaid() {

        UUID orderId = UUID.randomUUID();

        Order order = new Order();
        order.setStatus(OrderStatus.CANCELLED);

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        orderService.markAsPaid(orderId);

        assertThat(order.getStatus())
                .isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void shouldCancelPaymentPendingOrderAndPublishOrderCancelledEvent() {

        UUID orderId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        Order order = new Order();
        order.setId(orderId);
        order.setUser(user);
        order.setStatus(OrderStatus.PAYMENT_PENDING);
        order.setTotalAmount(BigDecimal.valueOf(50000));

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        orderService.cancelOrder(orderId);

        assertThat(order.getStatus())
                .isEqualTo(OrderStatus.CANCELLED);

        verify(outboxService).saveEvent(
                eq(AggregateType.ORDER),
                eq(orderId),
                eq(EventType.ORDER_CANCELLED),
                any(OrderCancelledEvent.class)
        );
    }

    @Test
    void shouldThrowExceptionWhenCancellingPaidOrder() {

        UUID orderId = UUID.randomUUID();

        Order order = new Order();
        order.setStatus(OrderStatus.PAID);

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.of(order));

        assertThrows(
                InvalidOrderStateException.class,
                () -> orderService.cancelOrder(orderId)
        );

        verify(outboxService, never()).saveEvent(
                any(),
                any(),
                any(),
                any()
        );
    }

    @Test
    void shouldThrowExceptionWhenOrderDoesNotExistWhileCancelling() {

        UUID orderId = UUID.randomUUID();

        when(orderRepository.findById(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> orderService.cancelOrder(orderId)
        );

        verify(outboxService, never()).saveEvent(
                any(),
                any(),
                any(),
                any()
        );
    }
}