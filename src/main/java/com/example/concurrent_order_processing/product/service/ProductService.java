package com.example.concurrent_order_processing.product.service;

import com.example.concurrent_order_processing.product.dto.CreateProductRequest;
import com.example.concurrent_order_processing.product.dto.ProductResponse;
import com.example.concurrent_order_processing.product.dto.UpdateProductRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ProductService {

    ProductResponse createProduct(CreateProductRequest request);

    ProductResponse updateProduct(UUID productId, UpdateProductRequest request);

    void deactivateProduct(UUID productId);

    void activateProduct(UUID productId);

    ProductResponse getProductById(UUID productId);

    Page<ProductResponse> getActiveProducts(Pageable pageable);

    ProductResponse getActiveProductById(UUID productId);

    Page<ProductResponse> getAllProducts(Pageable pageable);
}