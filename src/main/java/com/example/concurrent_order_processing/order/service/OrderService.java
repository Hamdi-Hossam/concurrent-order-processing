package com.example.concurrent_order_processing.order.service;

import com.example.concurrent_order_processing.admin.dto.AdminOrderStatusResponse;
import com.example.concurrent_order_processing.order.dto.request.CreateOrderRequest;
import com.example.concurrent_order_processing.order.dto.response.OrderResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderStatusResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderSummaryResponse;
import com.example.concurrent_order_processing.order.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface OrderService {

    UUID createOrder(UUID userId, CreateOrderRequest request);

    OrderResponse getOrderById(UUID orderId);

    Page<OrderSummaryResponse> getOrders(Pageable pageable);

    OrderStatusResponse getOrderStatus(UUID orderId);

    void cancelOrder(UUID orderId);

    void markAsPaid(UUID orderId);

    OrderResponse getOrderById(UUID orderId, UUID userId);

    Page<OrderSummaryResponse> getOrders(UUID userId, Pageable pageable);

    OrderStatusResponse getOrderStatus(UUID orderId, UUID userId);

    void cancelOrder(UUID orderId, UUID userId);

    AdminOrderStatusResponse updateOrderStatus(UUID orderId, OrderStatus newStatus);

}