package com.taphoa.shop.order.dto;

import com.taphoa.shop.order.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateOrderStatusRequest(
        @NotNull(message = "Trạng thái không được để trống")
        OrderStatus status
) {
}
