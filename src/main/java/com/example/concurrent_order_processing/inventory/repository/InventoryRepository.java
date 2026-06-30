package com.example.concurrent_order_processing.inventory.repository;

import com.example.concurrent_order_processing.inventory.entity.Inventory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryRepository extends JpaRepository<Inventory, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
       select i
       from Inventory i
       where i.product.id = :productId
       """)
    Optional<Inventory> findForUpdate(@Param("productId") UUID productId);

    Optional<Inventory> findByProduct_Id(UUID productId);

    List<Inventory> findByAvailableQuantityLessThanEqual(Integer threshold);

    long countByAvailableQuantityLessThanEqual(Integer threshold);
}