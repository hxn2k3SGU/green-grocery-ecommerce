package com.taphoa.shop.payment.dto;

public record VnpayReturnResponse(
        boolean success,
        String orderCode,
        String message
) {
}
