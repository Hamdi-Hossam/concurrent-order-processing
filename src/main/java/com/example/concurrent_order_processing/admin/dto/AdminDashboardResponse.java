package com.example.concurrent_order_processing.admin.dto;

import java.math.BigDecimal;

public record AdminDashboardResponse(
        long totalProducts,
        long activeProducts,
        long totalOrders,
        long paidOrders,
        long cancelledOrders,
        long pendingPayments,
        long completedPayments,
        long failedPayments,
        BigDecimal totalRevenue,
        long lowStockProducts,
        long failedOutboxEvents
) {
}