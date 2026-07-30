package com.taphoa.shop.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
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
}
