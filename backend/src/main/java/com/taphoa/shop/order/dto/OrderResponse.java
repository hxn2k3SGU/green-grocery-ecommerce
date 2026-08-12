package com.taphoa.shop.order.dto;

import com.taphoa.shop.order.Order;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderCode,
        /** ONLINE = khách đặt trên website, POS = nhân viên bán tại quầy. */
        String channel,
        String status,
        String paymentMethod,
        String paymentStatus,
        BigDecimal subtotal,
        String couponCode,
        BigDecimal discountAmount,
        BigDecimal shippingFee,
        BigDecimal total,
        String shippingName,
        String shippingPhone,
        String shippingAddress,
        String note,
        OffsetDateTime cancelledAt,
        String cancellationReason,
        String cancellationSource,
        /** Nhân viên đã lập hoá đơn — null với đơn khách tự đặt. */
        String createdByName,
        OffsetDateTime createdAt,
        List<OrderItemResponse> items
) {
    public static OrderResponse from(Order order) {
        return new OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getChannel().name(),
                order.getStatus().name(),
                order.getPaymentMethod().name(),
                order.getPaymentStatus().name(),
                order.getSubtotal(),
                order.getCouponCode(),
                order.getDiscountAmount(),
                order.getShippingFee(),
                order.getTotal(),
                order.getShippingName(),
                order.getShippingPhone(),
                order.getShippingAddress(),
                order.getNote(),
                order.getCancelledAt(),
                order.getCancellationReason(),
                order.getCancellationSource() == null ? null : order.getCancellationSource().name(),
                order.getCreatedBy() != null ? order.getCreatedBy().getFullName() : null,
                order.getCreatedAt(),
                order.getItems().stream().map(OrderItemResponse::from).toList()
        );
    }
}
