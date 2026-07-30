package com.taphoa.shop.order.dto;

import com.taphoa.shop.order.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateOrderRequest(
        @NotBlank(message = "Họ tên người nhận không được để trống")
        @Size(max = 150)
        String shippingName,

        @NotBlank(message = "Số điện thoại không được để trống")
        @Size(max = 20)
        String shippingPhone,

        @NotBlank(message = "Địa chỉ giao hàng không được để trống")
        @Size(max = 500)
        String shippingAddress,

        @Size(max = 500)
        String note,

        @NotNull(message = "Phương thức thanh toán không được để trống")
        PaymentMethod paymentMethod,

        @NotEmpty(message = "Đơn hàng phải có ít nhất 1 sản phẩm")
        @Valid
        List<OrderItemRequest> items,

        /**
         * Mã khuyến mãi, không bắt buộc. Chỉ nhận MÃ — số tiền giảm được máy chủ tự tính,
         * tuyệt đối không nhận từ trình duyệt, nếu không khách có thể tự khai giảm giá tuỳ ý.
         */
        @Size(max = 50, message = "Mã khuyến mãi quá dài")
        String couponCode
) {
}
