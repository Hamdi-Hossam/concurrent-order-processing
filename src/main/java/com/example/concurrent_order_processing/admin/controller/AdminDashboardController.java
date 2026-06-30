package com.example.concurrent_order_processing.admin.controller;

import com.example.concurrent_order_processing.admin.dto.AdminDashboardResponse;
import com.example.concurrent_order_processing.admin.service.AdminDashboardService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AdminDashboardController {

    private static final String DEFAULT_LOW_STOCK_THRESHOLD = "5";

    private final AdminDashboardService adminDashboardService;

    @GetMapping
    public AdminDashboardResponse getDashboard(
            @RequestParam(defaultValue = DEFAULT_LOW_STOCK_THRESHOLD)
            Integer lowStockThreshold
    ) {
        return adminDashboardService.getDashboard(lowStockThreshold);
    }
}