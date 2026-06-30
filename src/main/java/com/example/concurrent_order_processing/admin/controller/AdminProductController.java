package com.example.concurrent_order_processing.admin.controller;

import com.example.concurrent_order_processing.audit.annotation.Auditable;
import com.example.concurrent_order_processing.audit.enums.AuditAction;
import com.example.concurrent_order_processing.product.dto.CreateProductRequest;
import com.example.concurrent_order_processing.product.dto.ProductResponse;
import com.example.concurrent_order_processing.product.dto.UpdateProductRequest;
import com.example.concurrent_order_processing.product.service.ProductService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/products")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminProductController {

    private final ProductService productService;

    @Auditable(
            entityType = "PRODUCT",
            action = AuditAction.CREATE_PRODUCT,
            entityId = "#result.id()",
            newValue = "'Created product: ' + #result.name()"
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse createProduct(
            @Valid @RequestBody CreateProductRequest request
    ) {
        return productService.createProduct(request);
    }

    @GetMapping
    public Page<ProductResponse> getAllProducts(Pageable pageable) {
        return productService.getAllProducts(pageable);
    }

    @GetMapping("/{productId}")
    public ProductResponse getProductById(
            @PathVariable UUID productId
    ) {
        return productService.getProductById(productId);
    }

    @Auditable(
            entityType = "PRODUCT",
            action = AuditAction.UPDATE_PRODUCT,
            entityId = "#productId",
            newValue = "'Updated product'"
    )
    @PutMapping("/{productId}")
    public ProductResponse updateProduct(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        return productService.updateProduct(productId, request);
    }

    @Auditable(
            entityType = "PRODUCT",
            action = AuditAction.DEACTIVATE_PRODUCT,
            entityId = "#productId",
            newValue = "'Deactivated product'"
    )
    @PatchMapping("/{productId}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateProduct(
            @PathVariable UUID productId
    ) {
        productService.deactivateProduct(productId);
    }

    @Auditable(
            entityType = "PRODUCT",
            action = AuditAction.ACTIVATE_PRODUCT,
            entityId = "#productId",
            newValue = "'Activated product'"
    )
    @PatchMapping("/{productId}/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activateProduct(
            @PathVariable UUID productId
    ) {
        productService.activateProduct(productId);
    }
}