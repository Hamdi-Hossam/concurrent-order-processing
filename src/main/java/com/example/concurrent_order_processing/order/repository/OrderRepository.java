package com.example.concurrent_order_processing.order.repository;

import com.example.concurrent_order_processing.order.dto.response.OrderResponse;
import com.example.concurrent_order_processing.order.entity.Order;
import com.example.concurrent_order_processing.order.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    @EntityGraph(attributePaths = {"items", "items.product", "user"})
    Optional<Order> findWithItemsById(UUID id);

    @EntityGraph(attributePaths = {"items", "items.product", "user"})
    Optional<Order> findWithItemsByIdAndUser_Id(UUID orderId, UUID userId);

    @EntityGraph(attributePaths = {"user"})
    Page<Order> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    Page<Order> findByUser_Id(UUID userId, Pageable pageable);

    Optional<Order> findByIdAndUser_Id(UUID orderId, UUID userId);

    long countByStatus(OrderStatus status);
}
