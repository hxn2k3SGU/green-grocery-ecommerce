package com.taphoa.shop.review.dto;

import com.taphoa.shop.review.ProductReview;
import java.time.OffsetDateTime;

public record ReviewResponse(Long id, Long productId, String userName, Integer rating, String title,
        String comment, boolean verifiedPurchase, boolean visible, OffsetDateTime createdAt, OffsetDateTime updatedAt) {
    public static ReviewResponse from(ProductReview value) {
        return new ReviewResponse(value.getId(), value.getProduct().getId(), value.getUser().getFullName(),
                value.getRating(), value.getTitle(), value.getComment(), true, Boolean.TRUE.equals(value.getIsVisible()),
                value.getCreatedAt(), value.getUpdatedAt());
    }
}
