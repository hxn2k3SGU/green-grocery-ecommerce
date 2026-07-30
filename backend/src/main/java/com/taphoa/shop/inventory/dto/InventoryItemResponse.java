package com.taphoa.shop.inventory.dto;

import com.taphoa.shop.product.Product;

import java.math.BigDecimal;

/**
 * Một dòng trong bảng tồn kho.
 *
 * <p>Giá vốn chỉ được trả về cho vai trò QUẢN LÝ — nhân viên bán hàng không cần
 * biết cửa hàng lãi bao nhiêu trên mỗi món. Việc lọc nằm ở
 * {@code InventoryService.toResponse}.
 */
public record InventoryItemResponse(
        Long id,
        String name,
        String sku,
        String unit,
        String categoryName,
        Integer stockQuantity,
        BigDecimal price,
        BigDecimal salePrice,
        BigDecimal costPrice,
        BigDecimal stockValue,
        String stockLevel,
        Boolean isActive
) {
    /** Ngưỡng cảnh báo sắp hết hàng. */
    public static final int LOW_STOCK_THRESHOLD = 10;

    public static InventoryItemResponse from(Product product, boolean includeCost) {
        int stock = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        BigDecimal cost = product.getCostPrice() == null ? BigDecimal.ZERO : product.getCostPrice();

        return new InventoryItemResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getUnit(),
                product.getCategory() != null ? product.getCategory().getName() : null,
                stock,
                product.getPrice(),
                product.getSalePrice(),
                includeCost ? cost : null,
                includeCost ? cost.multiply(BigDecimal.valueOf(stock)) : null,
                stockLevelOf(stock),
                product.getIsActive()
        );
    }

    private static String stockLevelOf(int stock) {
        if (stock <= 0) {
            return "OUT_OF_STOCK";
        }
        return stock <= LOW_STOCK_THRESHOLD ? "LOW" : "OK";
    }
}
