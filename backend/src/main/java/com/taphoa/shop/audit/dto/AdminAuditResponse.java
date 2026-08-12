package com.taphoa.shop.audit.dto;

import com.taphoa.shop.audit.AdminAuditLog;
import java.time.OffsetDateTime;

public record AdminAuditResponse(Long id, Long actorId, String actorEmail, String method, String path,
        Integer status, String ipAddress, OffsetDateTime createdAt) {
    public static AdminAuditResponse from(AdminAuditLog value) {
        return new AdminAuditResponse(value.getId(), value.getActor() == null ? null : value.getActor().getId(),
                value.getActorEmail(), value.getHttpMethod(), value.getRequestPath(), value.getResponseStatus(),
                value.getIpAddress(), value.getCreatedAt());
    }
}
