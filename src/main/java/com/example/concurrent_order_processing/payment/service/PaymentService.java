package com.example.concurrent_order_processing.payment.service;

import com.example.concurrent_order_processing.events.model.OrderCreatedEvent;
import com.example.concurrent_order_processing.order.entity.Order;

import java.math.BigDecimal;

public interface PaymentService {

    void createPendingPayment(
            Order order,
            BigDecimal amount
    );

    void processPayment(OrderCreatedEvent event);
}