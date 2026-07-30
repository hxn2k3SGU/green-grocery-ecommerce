package com.taphoa.shop.coupon;

import com.taphoa.shop.coupon.dto.ValidateCouponRequest;
import com.taphoa.shop.coupon.dto.ValidateCouponResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/coupons")
@RequiredArgsConstructor
public class CouponController {

    private final CouponService couponService;

    /**
     * Xem thử mã trước khi đặt hàng. Cần đăng nhập để hạn chế việc dò mã hàng loạt.
     * Số tiền trả về chỉ để hiển thị — bước tạo đơn sẽ tính lại từ đầu.
     */
    @PostMapping("/validate")
    public ValidateCouponResponse validate(@Valid @RequestBody ValidateCouponRequest request) {
        return couponService.validate(request);
    }
}
