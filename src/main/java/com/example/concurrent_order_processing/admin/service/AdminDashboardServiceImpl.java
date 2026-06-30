package com.example.concurrent_order_processing.admin.service;

import com.example.concurrent_order_processing.admin.dto.AdminDashboardResponse;
import com.example.concurrent_order_processing.inventory.repository.InventoryRepository;
import com.example.concurrent_order_processing.order.enums.OrderStatus;
import com.example.concurrent_order_processing.order.repository.OrderRepository;
import com.example.concurrent_order_processing.outbox.enums.OutboxStatus;
import com.example.concurrent_order_processing.outbox.repository.OutboxRepository;
import com.example.concurrent_order_processing.payment.enums.PaymentStatus;
import com.example.concurrent_order_processing.payment.repository.PaymentRepository;
import com.example.concurrent_order_processing.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private static final int DEFAULT_LOW_STOCK_THRESHOLD = 5;

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final InventoryRepository inventoryRepository;
    private final OutboxRepository outboxRepository;

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard(Integer lowStockThreshold) {
        int threshold = resolveLowStockThreshold(lowStockThreshold);

        return new AdminDashboardResponse(
                productRepository.count(),
                productRepository.countByActiveTrue(),

                orderRepository.count(),
                orderRepository.countByStatus(OrderStatus.PAID),
                orderRepository.countByStatus(OrderStatus.CANCELLED),

                paymentRepository.countByStatus(PaymentStatus.PENDING),
                paymentRepository.countByStatus(PaymentStatus.COMPLETED),
                paymentRepository.countByStatus(PaymentStatus.FAILED),
                paymentRepository.sumAmountByStatus(PaymentStatus.COMPLETED),

                inventoryRepository.countByAvailableQuantityLessThanEqual(threshold),
                outboxRepository.countByStatus(OutboxStatus.FAILED)
        );
    }

    private int resolveLowStockThreshold(Integer lowStockThreshold) {
        return lowStockThreshold == null
                ? DEFAULT_LOW_STOCK_THRESHOLD
                : lowStockThreshold;
    }
}