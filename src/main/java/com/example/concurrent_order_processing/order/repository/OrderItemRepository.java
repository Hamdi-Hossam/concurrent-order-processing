package com.example.concurrent_order_processing.order.repository;

import com.example.concurrent_order_processing.order.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {
}