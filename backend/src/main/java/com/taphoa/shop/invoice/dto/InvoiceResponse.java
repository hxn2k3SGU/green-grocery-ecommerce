package com.taphoa.shop.invoice.dto;

import com.taphoa.shop.invoice.Invoice;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record InvoiceResponse(Long id, String invoiceNumber, Long orderId, String orderCode,
        BigDecimal subtotal, BigDecimal discountAmount, BigDecimal shippingFee, BigDecimal taxAmount,
        BigDecimal totalAmount, String buyerName, String buyerPhone, String buyerAddress, OffsetDateTime issuedAt) {
    public static InvoiceResponse from(Invoice value) {
        return new InvoiceResponse(value.getId(), value.getInvoiceNumber(), value.getOrder().getId(),
                value.getOrder().getOrderCode(), value.getSubtotal(), value.getDiscountAmount(),
                value.getShippingFee(), value.getTaxAmount(), value.getTotalAmount(), value.getBuyerName(),
                value.getBuyerPhone(), value.getBuyerAddress(), value.getIssuedAt());
    }
}
