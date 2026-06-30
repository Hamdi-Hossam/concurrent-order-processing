package com.example.concurrent_order_processing.inventory.service;

import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.inventory.dto.LowStockResponse;
import com.example.concurrent_order_processing.inventory.entity.Inventory;
import com.example.concurrent_order_processing.inventory.repository.InventoryRepository;
import com.example.concurrent_order_processing.order.entity.Order;
import com.example.concurrent_order_processing.order.entity.OrderItem;
import com.example.concurrent_order_processing.order.repository.OrderRepository;
import com.example.concurrent_order_processing.product.entity.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceImplTest {

    @Mock
    private InventoryRepository inventoryRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    @Test
    void shouldReleaseReservedInventoryForOrder() {

        UUID orderId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        Product product = new Product();
        product.setId(productId);

        OrderItem orderItem = new OrderItem();
        orderItem.setProduct(product);
        orderItem.setQuantity(2);

        Order order = new Order();
        order.getItems().add(orderItem);

        Inventory inventory = new Inventory();
        inventory.setProduct(product);
        inventory.setAvailableQuantity(3);
        inventory.setReservedQuantity(2);

        when(orderRepository.findWithItemsById(orderId))
                .thenReturn(Optional.of(order));

        when(inventoryRepository.findForUpdate(productId))
                .thenReturn(Optional.of(inventory));

        inventoryService.releaseReservationForOrder(orderId);

        assertThat(inventory.getAvailableQuantity()).isEqualTo(5);
        assertThat(inventory.getReservedQuantity()).isEqualTo(0);
    }

    @Test
    void shouldThrowExceptionWhenOrderDoesNotExistWhileReleasingReservation() {

        UUID orderId = UUID.randomUUID();

        when(orderRepository.findWithItemsById(orderId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> inventoryService.releaseReservationForOrder(orderId)
        );

        verify(inventoryRepository, never())
                .findForUpdate(any(UUID.class));
    }

    @Test
    void shouldThrowExceptionWhenInventoryDoesNotExistWhileReleasingReservation() {

        UUID orderId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();

        Product product = new Product();
        product.setId(productId);

        OrderItem orderItem = new OrderItem();
        orderItem.setProduct(product);
        orderItem.setQuantity(2);

        Order order = new Order();
        order.getItems().add(orderItem);

        when(orderRepository.findWithItemsById(orderId))
                .thenReturn(Optional.of(order));

        when(inventoryRepository.findForUpdate(productId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> inventoryService.releaseReservationForOrder(orderId)
        );
    }

    @Test
    void shouldReturnLowStockItems() {

        UUID productId = UUID.randomUUID();

        Product product = new Product();
        product.setName("Test Laptop");

        ReflectionTestUtils.setField(product, "id", productId);

        Inventory inventory = new Inventory();
        inventory.setProduct(product);
        inventory.setAvailableQuantity(3);
        inventory.setReservedQuantity(2);

        when(inventoryRepository.findByAvailableQuantityLessThanEqual(5))
                .thenReturn(List.of(inventory));

        List<LowStockResponse> response =
                inventoryService.getLowStockItems(5);

        assertThat(response).hasSize(1);

        LowStockResponse item = response.get(0);

        assertThat(item.productId()).isEqualTo(productId);
        assertThat(item.productName()).isEqualTo("Test Laptop");
        assertThat(item.availableQuantity()).isEqualTo(3);
        assertThat(item.reservedQuantity()).isEqualTo(2);
    }
}