package com.taphoa.shop.coupon.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

public record CouponRequest(
        @NotBlank(message = "Mã khuyến mãi không được để trống")
        @Size(min = 3, max = 50, message = "Mã phải từ 3 đến 50 ký tự")
        @Pattern(regexp = "^[A-Za-z0-9_-]+$",
                message = "Mã chỉ gồm chữ, số, gạch ngang và gạch dưới (không dấu, không khoảng trắng)")
        String code,

        @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
        String description,

        @NotNull(message = "Vui lòng chọn hình thức giảm giá")
        @Pattern(regexp = "PERCENT|FIXED", message = "Hình thức giảm giá không hợp lệ")
        String discountType,

        @NotNull(message = "Vui lòng nhập mức giảm")
        @DecimalMin(value = "0.01", message = "Mức giảm phải lớn hơn 0")
        BigDecimal discountValue,

        @DecimalMin(value = "0.01", message = "Số tiền giảm tối đa phải lớn hơn 0")
        BigDecimal maxDiscountAmount,

        @DecimalMin(value = "0", message = "Giá trị đơn tối thiểu phải >= 0")
        BigDecimal minOrderAmount,

        @Min(value = 1, message = "Giới hạn lượt dùng phải >= 1")
        Integer usageLimit,

        @Min(value = 1, message = "Giới hạn mỗi khách phải >= 1")
        Integer perCustomerLimit,

        Boolean firstOrderOnly,

        List<Long> categoryIds,
        List<Long> productIds,

        OffsetDateTime startsAt,
        OffsetDateTime expiresAt,
        Boolean isActive
) {
}
