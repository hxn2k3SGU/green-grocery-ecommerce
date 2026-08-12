package com.taphoa.shop.product.dto;

import com.taphoa.shop.product.Product;

import java.math.BigDecimal;
import java.util.List;

public record ProductDetailResponse(
        Long id,
        String name,
        String slug,
        String description,
        BigDecimal price,
        BigDecimal salePrice,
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
    public static ProductDetailResponse from(Product product) {
        return new ProductDetailResponse(
                product.getId(),
                product.getName(),
                product.getSlug(),
                product.getDescription(),
                product.getPrice(),
                product.getSalePrice(),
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
