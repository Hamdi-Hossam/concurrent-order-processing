package com.example.concurrent_order_processing.product.controller;

import com.example.concurrent_order_processing.product.dto.ProductResponse;
import com.example.concurrent_order_processing.product.service.ProductService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public Page<ProductResponse> getActiveProducts(Pageable pageable) {
        return productService.getActiveProducts(pageable);
    }

    @GetMapping("/{productId}")
    public ProductResponse getActiveProductById(
            @PathVariable UUID productId
    ) {
        return productService.getActiveProductById(productId);
    }
}