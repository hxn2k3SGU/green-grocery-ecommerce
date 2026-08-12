package com.taphoa.shop.payment.dto;

import com.taphoa.shop.payment.PaymentRefund;
import com.taphoa.shop.payment.PaymentRefundStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PaymentRefundResponse(Long id, Long orderId, String requestId, String gatewayTransactionNo,
        BigDecimal amount, PaymentRefundStatus status, String responseCode, String message,
        String requestedBy, OffsetDateTime requestedAt, OffsetDateTime completedAt) {
    public static PaymentRefundResponse from(PaymentRefund value) {
        return new PaymentRefundResponse(value.getId(), value.getOrder().getId(), value.getRequestId(),
                value.getGatewayTransactionNo(), value.getAmount(), value.getStatus(), value.getResponseCode(),
                value.getGatewayMessage(), value.getRequestedBy() == null ? null : value.getRequestedBy().getFullName(),
                value.getRequestedAt(), value.getCompletedAt());
    }
}
