package com.example.concurrent_order_processing.inventory.service;

import com.example.concurrent_order_processing.common.exception.BusinessRuleException;
import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.inventory.dto.InventoryResponse;
import com.example.concurrent_order_processing.inventory.dto.LowStockResponse;
import com.example.concurrent_order_processing.inventory.entity.Inventory;
import com.example.concurrent_order_processing.inventory.repository.InventoryRepository;
import com.example.concurrent_order_processing.order.entity.Order;
import com.example.concurrent_order_processing.order.entity.OrderItem;
import com.example.concurrent_order_processing.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryServiceImpl implements InventoryService {

    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    public void releaseReservationForOrder(UUID orderId) {
        Order order = findOrderWithItems(orderId);

        releaseReservation(order);
    }

    @Override
    public void releaseReservationForOrder(
            UUID orderId,
            UUID userId
    ) {
        Order order = findOrderWithItemsForUser(orderId, userId);

        releaseReservation(order);
    }

    @Override
    public void consumeReservationForOrder(UUID orderId) {
        Order order = findOrderWithItems(orderId);

        for (OrderItem item : order.getItems()) {
            Inventory inventory = findInventoryForUpdate(
                    item.getProduct().getId()
            );

            validateReservedQuantity(
                    inventory,
                    item.getQuantity()
            );

            inventory.setReservedQuantity(
                    inventory.getReservedQuantity() - item.getQuantity()
            );
        }
    }

    @Override
    public InventoryResponse restockProduct(
            UUID productId,
            Integer quantity
    ) {
        Inventory inventory = findInventoryForUpdate(productId);

        inventory.setAvailableQuantity(
                inventory.getAvailableQuantity() + quantity
        );

        return toInventoryResponse(inventory);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LowStockResponse> getLowStockItems(Integer threshold) {
        return inventoryRepository
                .findByAvailableQuantityLessThanEqual(threshold)
                .stream()
                .map(this::toLowStockResponse)
                .toList();
    }

    private Order findOrderWithItems(UUID orderId) {
        return orderRepository.findWithItemsById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));
    }

    private Order findOrderWithItemsForUser(
            UUID orderId,
            UUID userId
    ) {
        return orderRepository
                .findWithItemsByIdAndUser_Id(orderId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));
    }

    private Inventory findInventoryForUpdate(UUID productId) {
        return inventoryRepository.findForUpdate(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Inventory not found"));
    }

    private void releaseReservation(Order order) {
        for (OrderItem item : order.getItems()) {
            Inventory inventory = findInventoryForUpdate(
                    item.getProduct().getId()
            );

            validateReservedQuantity(
                    inventory,
                    item.getQuantity()
            );

            inventory.setAvailableQuantity(
                    inventory.getAvailableQuantity() + item.getQuantity()
            );

            inventory.setReservedQuantity(
                    inventory.getReservedQuantity() - item.getQuantity()
            );
        }
    }

    private void validateReservedQuantity(
            Inventory inventory,
            Integer requiredQuantity
    ) {
        if (inventory.getReservedQuantity() < requiredQuantity) {
            throw new BusinessRuleException(
                    "Insufficient reserved inventory"
            );
        }
    }

    private InventoryResponse toInventoryResponse(Inventory inventory) {
        return new InventoryResponse(
                inventory.getProduct().getId(),
                inventory.getProduct().getName(),
                inventory.getAvailableQuantity(),
                inventory.getReservedQuantity()
        );
    }

    private LowStockResponse toLowStockResponse(Inventory inventory) {
        return new LowStockResponse(
                inventory.getProduct().getId(),
                inventory.getProduct().getName(),
                inventory.getAvailableQuantity(),
                inventory.getReservedQuantity()
        );
    }
}