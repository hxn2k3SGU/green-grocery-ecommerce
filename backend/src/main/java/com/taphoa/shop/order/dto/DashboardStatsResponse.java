package com.taphoa.shop.order.dto;

import java.math.BigDecimal;

public record DashboardStatsResponse(
        long totalProducts,
        long totalCategories,
        long totalOrders,
        long pendingOrders,
        BigDecimal totalRevenue
) {
}
