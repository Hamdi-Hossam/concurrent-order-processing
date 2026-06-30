package com.example.concurrent_order_processing.admin.controller;

import com.example.concurrent_order_processing.audit.annotation.Auditable;
import com.example.concurrent_order_processing.audit.enums.AuditAction;
import com.example.concurrent_order_processing.inventory.dto.InventoryResponse;
import com.example.concurrent_order_processing.inventory.dto.LowStockResponse;
import com.example.concurrent_order_processing.inventory.dto.RestockInventoryRequest;
import com.example.concurrent_order_processing.inventory.service.InventoryService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/inventory")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminInventoryController {

    private static final String DEFAULT_LOW_STOCK_THRESHOLD = "5";

    private final InventoryService inventoryService;

    @GetMapping("/low-stock")
    public List<LowStockResponse> getLowStockItems(
            @RequestParam(defaultValue = DEFAULT_LOW_STOCK_THRESHOLD)
            Integer threshold
    ) {
        return inventoryService.getLowStockItems(threshold);
    }

    @Auditable(
            entityType = "INVENTORY",
            action = AuditAction.RESTOCK_INVENTORY,
            entityId = "#productId",
            newValue = "'Restocked quantity: ' + #request.quantity()"
    )
    @PatchMapping("/{productId}/restock")
    public InventoryResponse restockProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody RestockInventoryRequest request
    ) {
        return inventoryService.restockProduct(
                productId,
                request.quantity()
        );
    }
}