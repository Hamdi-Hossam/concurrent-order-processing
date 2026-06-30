package com.example.concurrent_order_processing.order.service;

import com.example.concurrent_order_processing.admin.dto.AdminOrderStatusResponse;
import com.example.concurrent_order_processing.common.exception.BusinessRuleException;
import com.example.concurrent_order_processing.common.exception.InsufficientInventoryException;
import com.example.concurrent_order_processing.common.exception.InvalidOrderStateException;
import com.example.concurrent_order_processing.common.exception.ResourceNotFoundException;
import com.example.concurrent_order_processing.events.model.AggregateType;
import com.example.concurrent_order_processing.events.model.EventType;
import com.example.concurrent_order_processing.events.model.OrderCancelledEvent;
import com.example.concurrent_order_processing.events.model.OrderCreatedEvent;
import com.example.concurrent_order_processing.inventory.entity.Inventory;
import com.example.concurrent_order_processing.inventory.repository.InventoryRepository;
import com.example.concurrent_order_processing.inventory.service.InventoryService;
import com.example.concurrent_order_processing.notification.enums.NotificationType;
import com.example.concurrent_order_processing.notification.service.NotificationService;
import com.example.concurrent_order_processing.order.dto.request.CreateOrderItemRequest;
import com.example.concurrent_order_processing.order.dto.request.CreateOrderRequest;
import com.example.concurrent_order_processing.order.dto.response.OrderResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderStatusResponse;
import com.example.concurrent_order_processing.order.dto.response.OrderSummaryResponse;
import com.example.concurrent_order_processing.order.entity.Order;
import com.example.concurrent_order_processing.order.entity.OrderItem;
import com.example.concurrent_order_processing.order.enums.OrderStatus;
import com.example.concurrent_order_processing.order.mapper.OrderMapper;
import com.example.concurrent_order_processing.order.repository.OrderRepository;
import com.example.concurrent_order_processing.outbox.service.OutboxService;
import com.example.concurrent_order_processing.payment.service.PaymentService;
import com.example.concurrent_order_processing.product.entity.Product;
import com.example.concurrent_order_processing.product.repository.ProductRepository;
import com.example.concurrent_order_processing.user.entity.User;
import com.example.concurrent_order_processing.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class OrderServiceImpl implements OrderService {

    private static final int LOW_STOCK_THRESHOLD = 5;

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final PaymentService paymentService;
    private final OutboxService outboxService;
    private final OrderMapper orderMapper;
    private final InventoryService inventoryService;
    private final NotificationService notificationService;

    @Override
    public UUID createOrder(
            UUID userId,
            CreateOrderRequest request
    ) {
        User user = findUserById(userId);

        Order order = createPendingOrder(user);

        BigDecimal totalAmount = processOrderItems(
                order,
                request.items()
        );

        order.setTotalAmount(totalAmount);

        Order savedOrder = orderRepository.save(order);

        paymentService.createPendingPayment(savedOrder, totalAmount);

        publishOrderCreatedEvent(savedOrder, user, totalAmount);

        return savedOrder.getId();
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(UUID orderId) {
        Order order = orderRepository.findWithItemsById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));

        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderById(
            UUID orderId,
            UUID userId
    ) {
        Order order = orderRepository
                .findWithItemsByIdAndUser_Id(orderId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));

        return orderMapper.toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> getOrders(Pageable pageable) {
        log.info("Retrieving all orders");

        return orderRepository.findAll(pageable)
                .map(orderMapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderSummaryResponse> getOrders(
            UUID userId,
            Pageable pageable
    ) {
        return orderRepository
                .findByUser_Id(userId, pageable)
                .map(orderMapper::toSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderStatusResponse getOrderStatus(UUID orderId) {
        Order order = findOrderById(orderId);

        return toOrderStatusResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderStatusResponse getOrderStatus(
            UUID orderId,
            UUID userId
    ) {
        Order order = orderRepository
                .findByIdAndUser_Id(orderId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));

        return toOrderStatusResponse(order);
    }

    @Override
    public void cancelOrder(UUID orderId) {
        Order order = findOrderById(orderId);

        cancelOrder(order);
    }

    @Override
    public void cancelOrder(
            UUID orderId,
            UUID userId
    ) {
        Order order = orderRepository.findByIdAndUser_Id(orderId, userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));

        cancelOrder(order);
    }

    @Override
    public void markAsPaid(UUID orderId) {
        Order order = findOrderById(orderId);

        if (order.getStatus() == OrderStatus.CANCELLED) {
            return;
        }

        order.setStatus(OrderStatus.PAID);
    }

    @Override
    public AdminOrderStatusResponse updateOrderStatus(
            UUID orderId,
            OrderStatus newStatus
    ) {
        Order order = findOrderById(orderId);

        OrderStatus currentStatus = order.getStatus();

        if (currentStatus == newStatus) {
            return toAdminOrderStatusResponse(order);
        }

        validateStatusTransition(currentStatus, newStatus);

        if (newStatus == OrderStatus.DELIVERED) {
            inventoryService.consumeReservationForOrder(orderId);
        }

        order.setStatus(newStatus);

        return toAdminOrderStatusResponse(order);
    }

    private User findUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));
    }

    private Order findOrderById(UUID orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));
    }

    private Product findProductById(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));
    }

    private Inventory findInventoryForUpdate(UUID productId) {
        return inventoryRepository.findForUpdate(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Inventory not found"));
    }

    private Order createPendingOrder(User user) {
        Order order = new Order();

        order.setUser(user);
        order.setStatus(OrderStatus.PAYMENT_PENDING);

        return order;
    }

    private BigDecimal processOrderItems(
            Order order,
            List<CreateOrderItemRequest> items
    ) {
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (CreateOrderItemRequest itemRequest : items) {
            Product product = findProductById(itemRequest.productId());

            validateProductIsAvailable(product);

            Inventory inventory = findInventoryForUpdate(product.getId());

            reserveInventory(
                    product,
                    inventory,
                    itemRequest.quantity()
            );

            OrderItem orderItem = createOrderItem(
                    order,
                    product,
                    itemRequest.quantity()
            );

            order.getItems().add(orderItem);

            totalAmount = totalAmount.add(orderItem.getSubtotal());
        }

        return totalAmount;
    }

    private void validateProductIsAvailable(Product product) {
        if (!Boolean.TRUE.equals(product.getActive())) {
            throw new BusinessRuleException("Product is not available");
        }
    }

    private void reserveInventory(
            Product product,
            Inventory inventory,
            Integer quantity
    ) {
        int oldAvailableQuantity = inventory.getAvailableQuantity();

        if (oldAvailableQuantity < quantity) {
            throw new InsufficientInventoryException(
                    "Insufficient stock for product: " + product.getName()
            );
        }

        int newAvailableQuantity = oldAvailableQuantity - quantity;

        inventory.setAvailableQuantity(newAvailableQuantity);
        inventory.setReservedQuantity(
                inventory.getReservedQuantity() + quantity
        );

        notifyAdminsIfLowStockThresholdCrossed(
                product.getName(),
                oldAvailableQuantity,
                newAvailableQuantity
        );
    }

    private OrderItem createOrderItem(
            Order order,
            Product product,
            Integer quantity
    ) {
        BigDecimal subtotal = calculateSubtotal(
                product.getPrice(),
                quantity
        );

        OrderItem orderItem = new OrderItem();

        orderItem.setOrder(order);
        orderItem.setProduct(product);
        orderItem.setQuantity(quantity);
        orderItem.setUnitPrice(product.getPrice());
        orderItem.setSubtotal(subtotal);

        return orderItem;
    }

    private BigDecimal calculateSubtotal(
            BigDecimal unitPrice,
            Integer quantity
    ) {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    private void cancelOrder(Order order) {
        if (!order.getStatus().canBeCancelled()) {
            throw new InvalidOrderStateException(
                    "Order cannot be cancelled in status: "
                            + order.getStatus()
            );
        }

        order.setStatus(OrderStatus.CANCELLED);

        publishOrderCancelledEvent(order);
    }

    private void publishOrderCreatedEvent(
            Order order,
            User user,
            BigDecimal totalAmount
    ) {
        outboxService.saveEvent(
                AggregateType.ORDER,
                order.getId(),
                EventType.ORDER_CREATED,
                new OrderCreatedEvent(
                        order.getId(),
                        user.getId(),
                        totalAmount
                )
        );
    }

    private void publishOrderCancelledEvent(Order order) {
        outboxService.saveEvent(
                AggregateType.ORDER,
                order.getId(),
                EventType.ORDER_CANCELLED,
                new OrderCancelledEvent(
                        order.getId(),
                        order.getUser().getId(),
                        order.getTotalAmount()
                )
        );
    }

    private void validateStatusTransition(
            OrderStatus currentStatus,
            OrderStatus newStatus
    ) {
        boolean validTransition = switch (currentStatus) {
            case PAID -> newStatus == OrderStatus.PROCESSING;
            case PROCESSING -> newStatus == OrderStatus.SHIPPED;
            case SHIPPED -> newStatus == OrderStatus.DELIVERED;
            default -> false;
        };

        if (!validTransition) {
            throw new BusinessRuleException(
                    "Invalid order status transition from "
                            + currentStatus
                            + " to "
                            + newStatus
            );
        }
    }

    private void notifyAdminsIfLowStockThresholdCrossed(
            String productName,
            int oldAvailableQuantity,
            int newAvailableQuantity
    ) {
        boolean crossedThreshold =
                oldAvailableQuantity > LOW_STOCK_THRESHOLD
                        && newAvailableQuantity <= LOW_STOCK_THRESHOLD;

        if (!crossedThreshold) {
            return;
        }

        notificationService.createNotificationForAdmins(
                NotificationType.LOW_STOCK,
                "Low stock alert: product "
                        + productName
                        + " has only "
                        + newAvailableQuantity
                        + " items available"
        );
    }

    private OrderStatusResponse toOrderStatusResponse(Order order) {
        return new OrderStatusResponse(
                order.getId(),
                order.getStatus()
        );
    }

    private AdminOrderStatusResponse toAdminOrderStatusResponse(Order order) {
        return new AdminOrderStatusResponse(
                order.getId(),
                order.getStatus()
        );
    }
}