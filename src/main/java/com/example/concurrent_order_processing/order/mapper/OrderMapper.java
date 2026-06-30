package com.example.concurrent_order_processing.order.mapper;

import com.example.concurrent_order_processing.order.dto.response.OrderItemResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderSummaryResponse;
import com.example.concurrent_order_processing.order.entity.Order;
import com.example.concurrent_order_processing.order.entity.OrderItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {

        List<OrderItemResponse> items = order.getItems()
                .stream()
                .map(this::toItemResponse)
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getUser().getId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                items
        );
    }

    private OrderItemResponse toItemResponse(OrderItem item) {

        return new OrderItemResponse(
                item.getProduct().getId(),
                item.getProduct().getName(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal()
        );
    }

    public OrderSummaryResponse toSummary(Order order) {

        return new OrderSummaryResponse(
                order.getId(),
                order.getUser().getId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt()
        );
    }
}