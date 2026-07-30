package com.taphoa.shop.coupon;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    Page<Coupon> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * Tăng số lượt đã dùng, nhưng CHỈ khi mã chưa hết lượt.
     *
     * <p>Viết dưới dạng một câu UPDATE có điều kiện thay vì "đọc rồi ghi" là có chủ đích:
     * nếu hai khách bấm đặt hàng cùng lúc với mã còn đúng 1 lượt, cách đọc-rồi-ghi sẽ cho
     * cả hai cùng qua. Ở đây CSDL tự khoá dòng, câu thứ hai trả về 0 dòng bị ảnh hưởng
     * nên ta biết mã đã hết và từ chối.
     *
     * @return số dòng được cập nhật — 0 nghĩa là mã đã hết lượt.
     */
    @Modifying
    @Query("""
            UPDATE Coupon c
               SET c.usedCount = c.usedCount + 1
             WHERE c.id = :id
               AND (c.usageLimit IS NULL OR c.usedCount < c.usageLimit)
            """)
    int tryConsume(@Param("id") Long id);

    /**
     * Trả lại một lượt dùng khi đơn hàng bị huỷ — nếu không, mã sẽ cạn dần vì
     * những đơn không bao giờ phát sinh doanh thu.
     *
     * <p>Điều kiện {@code usedCount > 0} chặn bộ đếm bị đẩy xuống âm khi cùng một
     * đơn vô tình bị huỷ hai lần.
     */
    @Modifying
    @Query("UPDATE Coupon c SET c.usedCount = c.usedCount - 1 WHERE c.id = :id AND c.usedCount > 0")
    int release(@Param("id") Long id);
}
