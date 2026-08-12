package com.taphoa.shop.coupon;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CouponUsageRepository extends JpaRepository<CouponUsage, Long> {
    long countByCouponIdAndUserIdAndReleasedAtIsNull(Long couponId, Long userId);
    Optional<CouponUsage> findByOrderCodeAndReleasedAtIsNull(String orderCode);
}
