package com.taphoa.shop.purchase.dto;

import com.taphoa.shop.purchase.PurchaseOrder;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record PurchaseOrderResponse(
        Long id,
        String code,
        Long supplierId,
        String supplierName,
        String status,
        BigDecimal totalAmount,
        String note,
        String createdByName,
        OffsetDateTime receivedAt,
        OffsetDateTime createdAt,
        List<PurchaseOrderItemResponse> items
) {
    public static PurchaseOrderResponse from(PurchaseOrder purchaseOrder) {
        return new PurchaseOrderResponse(
                purchaseOrder.getId(),
                purchaseOrder.getCode(),
                purchaseOrder.getSupplier().getId(),
                purchaseOrder.getSupplier().getName(),
                purchaseOrder.getStatus().name(),
                purchaseOrder.getTotalAmount(),
                purchaseOrder.getNote(),
                purchaseOrder.getCreatedBy() != null ? purchaseOrder.getCreatedBy().getFullName() : null,
                purchaseOrder.getReceivedAt(),
                purchaseOrder.getCreatedAt(),
                purchaseOrder.getItems().stream().map(PurchaseOrderItemResponse::from).toList()
        );
    }
}
