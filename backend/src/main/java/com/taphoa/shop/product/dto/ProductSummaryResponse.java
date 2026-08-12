package com.taphoa.shop.product.dto;

import com.taphoa.shop.product.Product;

import java.math.BigDecimal;

public record ProductSummaryResponse(
        Long id,
        String name,
        String slug,
        BigDecimal price,
        BigDecimal salePrice,
        String unit,
        String thumbnailUrl,
        Boolean isFeatured,
        Integer stockQuantity,
        String categoryName,
        String categorySlug,
        BigDecimal ratingAverage,
        Integer reviewCount
) {
    public static ProductSummaryResponse from(Product product) {
        return new ProductSummaryResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getPrice(),
                product.getSalePrice(),
                product.getUnit(),
                product.getThumbnailUrl(),
                product.getIsFeatured(),
                product.getStockQuantity(),
                product.getCategory().getName(),
                product.getCategory().getSlug(),
                product.getRatingAverage(),
                product.getReviewCount()
        );
    }
}
