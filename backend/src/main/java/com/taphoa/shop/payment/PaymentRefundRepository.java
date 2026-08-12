package com.taphoa.shop.payment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PaymentRefundRepository extends JpaRepository<PaymentRefund, Long> {
    List<PaymentRefund> findByOrderIdOrderByRequestedAtDesc(Long orderId);
    boolean existsByOrderIdAndStatus(Long orderId, PaymentRefundStatus status);
    @Query("select coalesce(sum(r.amount),0) from PaymentRefund r where r.order.id=:orderId and r.status=:status")
    BigDecimal sumAmount(@Param("orderId") Long orderId, @Param("status") PaymentRefundStatus status);
}
