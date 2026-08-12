package com.taphoa.shop.order;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;
import java.time.OffsetDateTime;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @Query("""
            SELECT o.id FROM Order o
             WHERE o.paymentMethod = com.taphoa.shop.order.PaymentMethod.VNPAY
               AND o.paymentStatus = com.taphoa.shop.order.PaymentStatus.UNPAID
               AND o.status = com.taphoa.shop.order.OrderStatus.PENDING
               AND o.paymentExpiresAt <= :now
             ORDER BY o.paymentExpiresAt
            """)
    List<Long> findExpiredUnpaidVnpayOrderIds(@Param("now") OffsetDateTime now, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id AND o.user.id = :userId")
    Optional<Order> findByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.orderCode = :orderCode")
    Optional<Order> findByOrderCodeForUpdate(@Param("orderCode") String orderCode);

    Page<Order> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    Optional<Order> findByIdAndUserId(Long id, Long userId);

    Optional<Order> findByOrderCode(String orderCode);

    boolean existsByOrderCode(String orderCode);

    Page<Order> findByStatusOrderByCreatedAtDesc(OrderStatus status, Pageable pageable);

    Page<Order> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(OrderStatus status);

    @Query("SELECT COALESCE(SUM(o.total), 0) FROM Order o WHERE o.paymentStatus = :status")
    BigDecimal sumTotalByPaymentStatus(@Param("status") PaymentStatus status);

    long countByUserId(Long userId);

    /** Số hoá đơn một nhân viên đã lập — dùng để chặn xoá nhân viên còn dữ liệu. */
    long countByCreatedById(Long createdById);

    Page<Order> findByChannelOrderByCreatedAtDesc(OrderChannel channel, Pageable pageable);

    Page<Order> findByChannelAndStatusOrderByCreatedAtDesc(
            OrderChannel channel, OrderStatus status, Pageable pageable);

    /** Tổng tiền khách đã mua, không tính các đơn đã hủy. */
    @Query("SELECT COALESCE(SUM(o.total), 0) FROM Order o WHERE o.user.id = :userId AND o.status <> :excludedStatus")
    BigDecimal sumTotalByUserIdExcludingStatus(
            @Param("userId") Long userId,
            @Param("excludedStatus") OrderStatus excludedStatus
    );

    @Query("""
            select distinct o from Order o join o.items i
            where o.user.id = :userId and i.product.id = :productId
              and o.status = com.taphoa.shop.order.OrderStatus.COMPLETED
            order by o.createdAt desc
            """)
    List<Order> findCompletedPurchasesForReview(@Param("userId") Long userId,
                                                @Param("productId") Long productId,
                                                Pageable pageable);
}
