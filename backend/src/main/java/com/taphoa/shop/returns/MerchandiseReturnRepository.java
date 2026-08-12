package com.taphoa.shop.returns;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;

public interface MerchandiseReturnRepository extends JpaRepository<MerchandiseReturn, Long> {
    List<MerchandiseReturn> findByOrderIdOrderByRequestedAtDesc(Long orderId);
    List<MerchandiseReturn> findByOrderIdAndStatusNot(Long orderId, ReturnStatus status);
    Page<MerchandiseReturn> findByStatusOrderByRequestedAtDesc(ReturnStatus status, Pageable pageable);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from MerchandiseReturn r where r.id = :id")
    Optional<MerchandiseReturn> findByIdForUpdate(Long id);
    @Query("select coalesce(sum(i.refundAmount),0) from MerchandiseReturn r join r.items i where r.order.id=:orderId and r.status=com.taphoa.shop.returns.ReturnStatus.COMPLETED")
    BigDecimal completedRefundAmount(@Param("orderId") Long orderId);
}
