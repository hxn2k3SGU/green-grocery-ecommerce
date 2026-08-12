package com.taphoa.shop.shipping.dto;

import com.taphoa.shop.shipping.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ShipmentResponse(Long id, Long orderId, String carrier, String trackingCode,
        ShipmentStatus status, BigDecimal shippingFee, OffsetDateTime estimatedDeliveryAt,
        OffsetDateTime pickedUpAt, OffsetDateTime deliveredAt, String note, OffsetDateTime updatedAt) {
    public static ShipmentResponse from(OrderShipment value) {
        return new ShipmentResponse(value.getId(), value.getOrder().getId(), value.getCarrier(), value.getTrackingCode(),
                value.getStatus(), value.getShippingFee(), value.getEstimatedDeliveryAt(), value.getPickedUpAt(),
                value.getDeliveredAt(), value.getNote(), value.getUpdatedAt());
    }
}
