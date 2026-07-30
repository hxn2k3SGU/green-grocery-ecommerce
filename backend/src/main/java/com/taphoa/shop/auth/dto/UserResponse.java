package com.taphoa.shop.auth.dto;

import com.taphoa.shop.user.User;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String role,
        String provider,
        boolean mustChangePassword
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().name(),
                user.getProvider().name(),
                user.isMustChangePassword()
        );
    }
}
