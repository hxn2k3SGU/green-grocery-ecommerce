package com.taphoa.shop.shipping.dto;

import com.taphoa.shop.shipping.ShipmentStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record ShipmentRequest(@NotBlank @Size(max = 100) String carrier,
        @Size(max = 100) String trackingCode, @NotNull ShipmentStatus status,
        @NotNull @DecimalMin("0") BigDecimal shippingFee, OffsetDateTime estimatedDeliveryAt,
        @Size(max = 500) String note) {}
