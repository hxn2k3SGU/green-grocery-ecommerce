package com.taphoa.shop.purchase;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PurchaseOrder p WHERE p.id = :id")
    Optional<PurchaseOrder> findByIdForUpdate(@Param("id") Long id);

    Page<PurchaseOrder> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<PurchaseOrder> findByStatusOrderByCreatedAtDesc(PurchaseStatus status, Pageable pageable);

    boolean existsByCode(String code);

    long countBySupplierId(Long supplierId);

    /** Tổng tiền hàng đã nhập trong kỳ — hiển thị ở trang thống kê. */
    @Query("""
            SELECT COALESCE(SUM(p.totalAmount), 0) FROM PurchaseOrder p
             WHERE p.status = com.taphoa.shop.purchase.PurchaseStatus.RECEIVED
               AND p.receivedAt >= :from AND p.receivedAt < :to
            """)
    BigDecimal sumReceivedBetween(@Param("from") OffsetDateTime from, @Param("to") OffsetDateTime to);
}
