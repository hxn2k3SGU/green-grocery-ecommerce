package com.taphoa.shop.order.dto;

import com.taphoa.shop.order.OrderStatusHistory;
import java.time.OffsetDateTime;

public record OrderStatusHistoryResponse(
        Long id, String fromStatus, String toStatus, String source,
        Long actorId, String actorName, String note, OffsetDateTime createdAt
) {
    public static OrderStatusHistoryResponse from(OrderStatusHistory value) {
        return new OrderStatusHistoryResponse(
                value.getId(),
                value.getFromStatus() == null ? null : value.getFromStatus().name(),
                value.getToStatus().name(), value.getSource().name(),
                value.getActor() == null ? null : value.getActor().getId(),
                value.getActor() == null ? null : value.getActor().getFullName(),
                value.getNote(), value.getCreatedAt()
        );
    }
}
