package com.taphoa.shop.order.dto;

import com.taphoa.shop.order.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Một lượt bán tại quầy. Không có địa chỉ giao hàng và phí vận chuyển —
 * khách thanh toán bằng tiền mặt hoặc VNPay rồi cầm hàng về ngay.
 */
public record PosSaleRequest(
        @NotEmpty(message = "Hoá đơn phải có ít nhất một sản phẩm")
        @Valid
        List<OrderItemRequest> items,

        @NotNull(message = "Vui lòng chọn phương thức thanh toán")
        PaymentMethod paymentMethod,

        /** Bỏ trống thì ghi là "Khách lẻ". */
        @Size(max = 150, message = "Tên khách hàng tối đa 150 ký tự")
        String customerName,

        @Pattern(regexp = "^$|^0\\d{9,10}$", message = "Số điện thoại phải gồm 10-11 số và bắt đầu bằng 0")
        String customerPhone,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
) {
}
