package com.taphoa.shop.order.dto;

import jakarta.validation.constraints.Size;

public record CancelOrderRequest(
        @Size(max = 500, message = "Lý do hủy không được vượt quá 500 ký tự")
        String reason
) {
}
