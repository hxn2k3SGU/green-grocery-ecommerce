package com.taphoa.shop.inventory.dto;

import java.math.BigDecimal;

/**
 * Tóm tắt tình trạng kho hiển thị ở đầu trang tồn kho.
 *
 * <p>{@code totalStockValue} chỉ có giá trị với vai trò QUẢN LÝ, nhân viên nhận null.
 */
public record InventorySummaryResponse(
        long totalProducts,
        long outOfStockCount,
        long lowStockCount,
        long totalQuantity,
        BigDecimal totalStockValue
) {
}
