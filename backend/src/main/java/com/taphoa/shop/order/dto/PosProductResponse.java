package com.taphoa.shop.order.dto;

import com.taphoa.shop.product.Product;

import java.math.BigDecimal;

/**
 * Sản phẩm hiển thị trên màn hình bán hàng. Cố tình KHÔNG có giá vốn:
 * nhân viên bán hàng không cần biết cửa hàng lãi bao nhiêu trên mỗi món.
 */
public record PosProductResponse(
        Long id,
        String name,
        String sku,
        String unit,
        BigDecimal price,
        Integer stockQuantity,
        String thumbnailUrl
) {
    public static PosProductResponse from(Product product) {
        return new PosProductResponse(
                product.getId(),
                product.getName(),
                product.getSku(),
                product.getUnit(),
                // Giá bán thực tế: ưu tiên giá khuyến mãi nếu đang có.
                product.getSalePrice() != null ? product.getSalePrice() : product.getPrice(),
                product.getStockQuantity(),
                product.getThumbnailUrl()
        );
    }
}
