package com.example.concurrent_order_processing.admin.service;

import com.example.concurrent_order_processing.admin.dto.AdminDashboardResponse;

public interface AdminDashboardService {

    AdminDashboardResponse getDashboard(Integer lowStockThreshold);
}