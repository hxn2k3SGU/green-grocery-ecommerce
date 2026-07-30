package com.taphoa.shop.user.dto;

import com.taphoa.shop.user.User;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Thông tin chi tiết tài khoản hiển thị ở trang "Tài khoản của tôi",
 * kèm vài số liệu mua sắm tổng hợp từ bảng orders.
 */
public record UserProfileResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        String provider,
        boolean mustChangePassword,
        String avatarUrl,
        OffsetDateTime createdAt,
        long totalOrders,
        BigDecimal totalSpent
) {
    public static UserProfileResponse from(User user, long totalOrders, BigDecimal totalSpent) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().name(),
                user.getProvider().name(),
                user.isMustChangePassword(),
                user.getAvatarUrl(),
                user.getCreatedAt(),
                totalOrders,
                totalSpent
        );
    }
}
