package com.taphoa.shop.auth.dto;

public record AuthResponse(
        String accessToken,
        UserResponse user
) {
}
