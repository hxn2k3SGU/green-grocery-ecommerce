package com.taphoa.shop.notification.dto;

import com.taphoa.shop.notification.Notification;
import java.time.OffsetDateTime;

public record NotificationResponse(Long id, String type, String title, String message, String actionUrl,
        boolean read, OffsetDateTime createdAt, OffsetDateTime readAt) {
    public static NotificationResponse from(Notification value) {
        return new NotificationResponse(value.getId(), value.getNotificationType(), value.getTitle(), value.getMessage(),
                value.getActionUrl(), Boolean.TRUE.equals(value.getIsRead()), value.getCreatedAt(), value.getReadAt());
    }
}
