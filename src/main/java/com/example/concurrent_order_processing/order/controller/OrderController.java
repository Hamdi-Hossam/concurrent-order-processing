package com.example.concurrent_order_processing.order.controller;

import com.example.concurrent_order_processing.audit.annotation.Auditable;
import com.example.concurrent_order_processing.audit.enums.AuditAction;
import com.example.concurrent_order_processing.order.dto.request.CreateOrderRequest;
import com.example.concurrent_order_processing.order.dto.response.CreateOrderResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderStatusResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderSummaryResponse;
import com.example.concurrent_order_processing.order.service.OrderCancellationService;
import com.example.concurrent_order_processing.order.service.OrderService;
import com.example.concurrent_order_processing.user.entity.User;
import com.example.concurrent_order_processing.user.enums.UserRole;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class OrderController {

    private final OrderService orderService;
    private final OrderCancellationService orderCancellationService;

    @Auditable(
            entityType = "ORDER",
            action = AuditAction.CREATE_ORDER,
            entityId = "#result.orderId()",
            newValue = "'Created order'"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateOrderResponse createOrder(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        UUID orderId = orderService.createOrder(
                currentUserId(currentUser),
                request
        );

        return new CreateOrderResponse(orderId);
    }

    @GetMapping
    public Page<OrderSummaryResponse> getOrders(
            @AuthenticationPrincipal User currentUser,
            Pageable pageable
    ) {
        if (isAdmin(currentUser)) {
            return orderService.getOrders(pageable);
        }

        return orderService.getOrders(
                currentUserId(currentUser),
                pageable
        );
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrderById(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID orderId
    ) {
        if (isAdmin(currentUser)) {
            return orderService.getOrderById(orderId);
        }

        return orderService.getOrderById(
                orderId,
                currentUserId(currentUser)
        );
    }

    @GetMapping("/{orderId}/status")
    public OrderStatusResponse getOrderStatus(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID orderId
    ) {
        if (isAdmin(currentUser)) {
            return orderService.getOrderStatus(orderId);
        }

        return orderService.getOrderStatus(
                orderId,
                currentUserId(currentUser)
        );
    }

    @Auditable(
            entityType = "ORDER",
            action = AuditAction.CANCEL_ORDER,
            entityId = "#orderId",
            newValue = "'Cancelled order'"
    )
    @PatchMapping("/{orderId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelOrder(
            @AuthenticationPrincipal User currentUser,
            @PathVariable UUID orderId
    ) {
        if (isAdmin(currentUser)) {
            orderCancellationService.cancelOrder(orderId);
            return;
        }

        orderCancellationService.cancelOrder(
                orderId,
                currentUserId(currentUser)
        );
    }

    private boolean isAdmin(User user) {
        return user.getRole() == UserRole.ADMIN;
    }

    private UUID currentUserId(User user) {
        return user.getId();
    }
}