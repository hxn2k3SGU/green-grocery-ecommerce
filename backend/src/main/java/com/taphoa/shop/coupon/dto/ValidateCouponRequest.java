package com.taphoa.shop.coupon.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ValidateCouponRequest(
        @NotBlank(message = "Vui lòng nhập mã khuyến mãi")
        String code,

        @NotNull(message = "Thiếu giá trị đơn hàng")
        @DecimalMin(value = "0", message = "Giá trị đơn hàng không hợp lệ")
        BigDecimal subtotal
) {
}
