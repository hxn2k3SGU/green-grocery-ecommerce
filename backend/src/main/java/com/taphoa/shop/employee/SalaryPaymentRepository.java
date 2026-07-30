package com.taphoa.shop.employee;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface SalaryPaymentRepository extends JpaRepository<SalaryPayment, Long> {

    Page<SalaryPayment> findByPeriodYearAndPeriodMonthOrderByEmployeeEmployeeCodeAsc(
            Integer periodYear, Integer periodMonth, Pageable pageable);

    Page<SalaryPayment> findAllByOrderByPeriodYearDescPeriodMonthDescIdDesc(Pageable pageable);

    boolean existsByEmployeeIdAndPeriodYearAndPeriodMonth(Long employeeId, Integer year, Integer month);

    long countByEmployeeId(Long employeeId);

    /**
     * Tổng quỹ lương ĐÃ CHI trong một khoảng tháng — dùng để trừ ra lợi nhuận ròng
     * ở trang thống kê. Chỉ tính bảng lương trạng thái PAID: lương mới lập nhưng
     * chưa chi thì chưa phải chi phí thực tế.
     */
    @Query("""
            SELECT COALESCE(SUM(s.netAmount), 0) FROM SalaryPayment s
             WHERE s.status = com.taphoa.shop.employee.SalaryStatus.PAID
               AND (s.periodYear * 100 + s.periodMonth) BETWEEN :fromKey AND :toKey
            """)
    BigDecimal sumPaidBetween(@Param("fromKey") int fromKey, @Param("toKey") int toKey);
}
