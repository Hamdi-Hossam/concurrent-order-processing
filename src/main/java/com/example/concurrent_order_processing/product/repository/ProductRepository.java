package com.example.concurrent_order_processing.product.repository;

import com.example.concurrent_order_processing.product.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID> {
    Page<Product> findByActiveTrue(Pageable pageable);

    boolean existsByNameIgnoreCase(String name);

    Optional<Product> findByIdAndActiveTrue(UUID productId);

    long countByActiveTrue();

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);
}
