package com.taphoa.shop.purchase.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record PurchaseOrderItemRequest(
        @NotNull(message = "Vui lòng chọn sản phẩm")
        Long productId,

        @NotNull(message = "Vui lòng nhập số lượng")
        @Min(value = 1, message = "Số lượng phải lớn hơn 0")
        Integer quantity,

        @NotNull(message = "Vui lòng nhập giá nhập")
        @DecimalMin(value = "0", message = "Giá nhập không được âm")
        @Digits(integer = 10, fraction = 2, message = "Giá nhập không hợp lệ")
        BigDecimal unitCost
) {
}
