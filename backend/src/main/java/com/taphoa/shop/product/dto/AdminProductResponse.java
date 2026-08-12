package com.taphoa.shop.product.dto;

import com.taphoa.shop.product.Product;

import java.math.BigDecimal;
import java.util.List;

/**
 * Sản phẩm nhìn từ khu quản trị — giống {@link ProductDetailResponse} nhưng có
 * thêm GIÁ VỐN và lãi gộp dự kiến.
 *
 * <p>Sở dĩ phải tách thành DTO riêng thay vì thêm cột vào {@code ProductDetailResponse}:
 * DTO đó được trả về ở endpoint công khai {@code GET /api/products}. Nhét giá vốn
 * vào đó là công bố biên lợi nhuận của cửa hàng cho bất kỳ ai mở tab Network.
 *
 * <p>Các trường được giữ PHẲNG và trùng tên với {@code ProductDetailResponse} để
 * giao diện quản trị hiện có không phải sửa gì.
 */
public record AdminProductResponse(
        Long id,
        String name,
        String slug,
        String description,
        BigDecimal price,
        BigDecimal salePrice,
        BigDecimal costPrice,
        /** Lãi gộp dự kiến trên một đơn vị, theo giá bán đang áp dụng. */
        BigDecimal expectedMargin,
        String sku,
        Integer stockQuantity,
        String unit,
        String thumbnailUrl,
        List<String> images,
        Boolean isFeatured,
        Boolean isActive,
        Long categoryId,
        String categoryName,
        String categorySlug,
        BigDecimal ratingAverage,
        Integer reviewCount
) {
    public static AdminProductResponse from(Product product) {
        BigDecimal cost = product.getCostPrice() == null ? BigDecimal.ZERO : product.getCostPrice();
        BigDecimal sellingPrice = product.getSalePrice() != null ? product.getSalePrice() : product.getPrice();

        return new AdminProductResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getPrice(),
                product.getSalePrice(),
                cost,
                sellingPrice.subtract(cost),
                product.getSku(),
                product.getStockQuantity(),
                product.getUnit(),
                product.getThumbnailUrl(),
                product.getImages().stream()
                        .sorted((a, b) -> a.getSortOrder().compareTo(b.getSortOrder()))
                        .map(image -> image.getImageUrl())
                        .toList(),
                product.getIsFeatured(),
                product.getIsActive(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getCategory().getSlug(),
                product.getRatingAverage(),
                product.getReviewCount()
        );
    }
}
