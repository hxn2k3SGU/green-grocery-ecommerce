package com.taphoa.shop.security.dto;

import com.taphoa.shop.security.AuthSession;
import java.time.OffsetDateTime;

public record AuthSessionResponse(String id, String ipAddress, String userAgent, OffsetDateTime createdAt,
        OffsetDateTime lastSeenAt, OffsetDateTime expiresAt, boolean current, boolean revoked) {
    public static AuthSessionResponse from(AuthSession value, String currentId) {
        return new AuthSessionResponse(value.getId(), value.getIpAddress(), value.getUserAgent(), value.getCreatedAt(),
                value.getLastSeenAt(), value.getExpiresAt(), value.getId().equals(currentId), value.getRevokedAt() != null);
    }
}
