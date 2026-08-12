package com.taphoa.shop.coupon.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.List;

public record ValidateCouponRequest(
        @NotBlank(message = "Vui lòng nhập mã khuyến mãi")
        String code,

        @NotNull(message = "Thiếu giá trị đơn hàng")
        @DecimalMin(value = "0", message = "Giá trị đơn hàng không hợp lệ")
        BigDecimal subtotal,

        @Valid
        List<Item> items
) {
    public record Item(
            @NotNull Long productId,
            @NotNull @Min(1) Integer quantity
    ) {
    }
}
