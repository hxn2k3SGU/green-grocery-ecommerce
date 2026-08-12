package com.taphoa.shop.payment.dto;

import com.taphoa.shop.payment.PaymentTransaction;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PaymentTransactionResponse(
        Long id,
        String provider,
        String gatewayTransactionNo,
        BigDecimal amount,
        String status,
        String responseCode,
        String gatewayStatus,
        String bankCode,
        String cardType,
        OffsetDateTime paidAt,
        String firstCallbackSource,
        String lastCallbackSource,
        Integer callbackCount,
        OffsetDateTime receivedAt,
        OffsetDateTime lastReceivedAt
) {
    public static PaymentTransactionResponse from(PaymentTransaction value) {
        return new PaymentTransactionResponse(
                value.getId(), value.getProvider(), value.getGatewayTransactionNo(), value.getAmount(),
                value.getStatus().name(), value.getResponseCode(), value.getGatewayStatus(),
                value.getBankCode(), value.getCardType(), value.getPaidAt(),
                value.getFirstCallbackSource().name(), value.getLastCallbackSource().name(),
                value.getCallbackCount(), value.getReceivedAt(), value.getLastReceivedAt()
        );
    }
}
