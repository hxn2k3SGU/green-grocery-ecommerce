package com.taphoa.shop.coupon.dto;

import com.taphoa.shop.coupon.Coupon;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record CouponResponse(
        Long id,
        String code,
        String description,
        String discountType,
        BigDecimal discountValue,
        BigDecimal maxDiscountAmount,
        BigDecimal minOrderAmount,
        Integer usageLimit,
        Integer usedCount,
        Integer perCustomerLimit,
        Boolean firstOrderOnly,
        List<Long> categoryIds,
        List<Long> productIds,
        OffsetDateTime startsAt,
        OffsetDateTime expiresAt,
        Boolean isActive,
        /** Còn dùng được hay không — gộp sẵn mọi điều kiện để giao diện khỏi tự suy luận. */
        Boolean usable,
        OffsetDateTime createdAt
) {
    public static CouponResponse from(Coupon c) {
        boolean usable = Boolean.TRUE.equals(c.getIsActive())
                && !c.isExpired()
                && !c.isNotStartedYet()
                && !c.isExhausted();

        return new CouponResponse(
                c.getId(),
                c.getCode(),
                c.getDescription(),
                c.getDiscountType().name(),
                c.getDiscountValue(),
                c.getMaxDiscountAmount(),
                c.getMinOrderAmount(),
                c.getUsageLimit(),
                c.getUsedCount(),
                c.getPerCustomerLimit(),
                c.getFirstOrderOnly(),
                c.getCategories().stream().map(com.taphoa.shop.category.Category::getId).sorted().toList(),
                c.getProducts().stream().map(com.taphoa.shop.product.Product::getId).sorted().toList(),
                c.getStartsAt(),
                c.getExpiresAt(),
                c.getIsActive(),
                usable,
                c.getCreatedAt()
        );
    }
}
