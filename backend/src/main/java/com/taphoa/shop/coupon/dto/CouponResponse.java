package com.taphoa.shop.coupon.dto;

import com.taphoa.shop.coupon.Coupon;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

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
                c.getStartsAt(),
                c.getExpiresAt(),
                c.getIsActive(),
                usable,
                c.getCreatedAt()
        );
    }
}
