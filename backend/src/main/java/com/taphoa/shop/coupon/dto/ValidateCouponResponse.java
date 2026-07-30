package com.taphoa.shop.coupon.dto;

import java.math.BigDecimal;

/**
 * Kết quả xem thử một mã khuyến mãi.
 *
 * <p>Chỉ dùng để HIỂN THỊ cho khách xem trước. Số tiền giảm thật luôn được tính lại
 * ở bước tạo đơn hàng — không bao giờ tin con số do trình duyệt gửi lên.
 */
public record ValidateCouponResponse(
        String code,
        String description,
        BigDecimal discountAmount,
        BigDecimal subtotalAfterDiscount
) {
}
