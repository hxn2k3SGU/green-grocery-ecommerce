package com.taphoa.shop.payment.dto;

import jakarta.validation.constraints.NotNull;

public record CreatePaymentUrlRequest(
        @NotNull(message = "Đơn hàng không được để trống")
        Long orderId
) {
}
