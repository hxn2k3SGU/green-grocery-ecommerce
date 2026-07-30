package com.taphoa.shop.product.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

public record ProductRequest(
        @NotBlank(message = "Tên sản phẩm không được để trống")
        @Size(max = 200, message = "Tên sản phẩm tối đa 200 ký tự")
        String name,

        String description,

        @NotNull(message = "Giá sản phẩm không được để trống")
        @DecimalMin(value = "0", inclusive = true, message = "Giá sản phẩm phải >= 0")
        BigDecimal price,

        @DecimalMin(value = "0", inclusive = true, message = "Giá khuyến mãi phải >= 0")
        BigDecimal salePrice,

        /**
         * Giá vốn khởi tạo. Bỏ trống thì giữ nguyên giá vốn hiện có — nhập hàng
         * qua phiếu nhập sẽ tự tính lại theo bình quân gia quyền, nên trường này
         * chỉ dùng cho sản phẩm chưa từng nhập lần nào.
         */
        @DecimalMin(value = "0", inclusive = true, message = "Giá vốn phải >= 0")
        BigDecimal costPrice,

        String sku,

        @NotNull(message = "Số lượng tồn kho không được để trống")
        @Min(value = 0, message = "Số lượng tồn kho phải >= 0")
        Integer stockQuantity,

        @NotBlank(message = "Đơn vị tính không được để trống")
        String unit,

        @NotNull(message = "Danh mục không được để trống")
        Long categoryId,

        String thumbnailUrl,

        List<String> images,

        Boolean isFeatured,
        Boolean isActive
) {
}
