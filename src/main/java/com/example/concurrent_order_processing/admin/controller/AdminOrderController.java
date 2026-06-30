package com.example.concurrent_order_processing.admin.controller;

import com.example.concurrent_order_processing.admin.dto.AdminOrderStatusResponse;
import com.example.concurrent_order_processing.admin.dto.AdminUpdateOrderStatusRequest;
import com.example.concurrent_order_processing.audit.annotation.Auditable;
import com.example.concurrent_order_processing.audit.enums.AuditAction;
import com.example.concurrent_order_processing.order.service.OrderService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminOrderController {

    private final OrderService orderService;

    @Auditable(
            entityType = "ORDER",
            action = AuditAction.UPDATE_ORDER_STATUS,
            entityId = "#orderId",
            newValue = "'Updated order status to: ' + #request.status()"
    )
    @PatchMapping("/{orderId}/status")
    public AdminOrderStatusResponse updateOrderStatus(
            @PathVariable UUID orderId,
            @Valid @RequestBody AdminUpdateOrderStatusRequest request
    ) {
        return orderService.updateOrderStatus(
                orderId,
                request.status()
        );
    }
}