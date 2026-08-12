package com.taphoa.shop.returns.dto;

import com.taphoa.shop.returns.MerchandiseReturn;
import com.taphoa.shop.returns.ReturnStatus;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record ReturnResponse(Long id, String returnCode, Long orderId, String orderCode, ReturnStatus status,
        String reason, String customerNote, String staffNote, BigDecimal refundAmount,
        List<Item> items, OffsetDateTime requestedAt, OffsetDateTime reviewedAt, OffsetDateTime completedAt) {
    public record Item(Long orderItemId, String productName, Integer quantity, BigDecimal refundAmount) {}
    public static ReturnResponse from(MerchandiseReturn value) {
        List<Item> items = value.getItems().stream().map(item -> new Item(item.getOrderItem().getId(),
                item.getOrderItem().getProductName(), item.getQuantity(), item.getRefundAmount())).toList();
        BigDecimal total = items.stream().map(Item::refundAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ReturnResponse(value.getId(), value.getReturnCode(), value.getOrder().getId(),
                value.getOrder().getOrderCode(), value.getStatus(), value.getReason(), value.getCustomerNote(),
                value.getStaffNote(), total, items, value.getRequestedAt(), value.getReviewedAt(), value.getCompletedAt());
    }
}
