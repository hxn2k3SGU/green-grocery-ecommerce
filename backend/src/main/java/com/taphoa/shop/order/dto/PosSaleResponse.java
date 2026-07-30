package com.taphoa.shop.order.dto;

/**
 * Kết quả lập hoá đơn tại quầy. Với tiền mặt, {@code paymentUrl} là null; với VNPay,
 * nhân viên được chuyển ngay tới URL này để khách quét mã hoặc chọn ngân hàng.
 */
public record PosSaleResponse(
        OrderResponse order,
        String paymentUrl
) {
}
