package com.taphoa.shop.purchase.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PurchaseOrderRequest(
        @NotNull(message = "Vui lòng chọn nhà cung cấp")
        Long supplierId,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note,

        @NotEmpty(message = "Phiếu nhập phải có ít nhất một sản phẩm")
        @Valid
        List<PurchaseOrderItemRequest> items
) {
}
