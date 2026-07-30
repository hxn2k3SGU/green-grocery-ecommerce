package com.taphoa.shop.employee;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * Một dòng lương của một nhân viên trong một tháng.
 *
 * <p>Ràng buộc UNIQUE (employee, năm, tháng) trong migration V6 đảm bảo không
 * lập trùng bảng lương — chặn việc trả lương hai lần cho cùng một tháng.
 */
@Entity
@Table(name = "salary_payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(name = "period_month", nullable = false)
    private Integer periodMonth;

    @Column(name = "period_year", nullable = false)
    private Integer periodYear;

    /**
     * Ảnh chụp lương cơ bản lúc lập bảng. Tăng lương tháng sau KHÔNG được
     * làm thay đổi con số của bảng lương đã chốt tháng trước.
     */
    @Column(name = "base_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal baseSalary;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal bonus = BigDecimal.ZERO;

    @Column(nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal deduction = BigDecimal.ZERO;

    /** Thực lĩnh = lương cơ bản + thưởng − khấu trừ. Luôn do máy chủ tự tính. */
    @Column(name = "net_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal netAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private SalaryStatus status = SalaryStatus.PENDING;

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    @Column(length = 500)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    /**
     * Tính lại thực lĩnh. Không cho âm: khấu trừ lớn hơn tổng thu nhập thì
     * thực lĩnh bằng 0 (cột net_amount có CHECK >= 0, để âm sẽ vỡ ở tầng CSDL).
     */
    public void recalculateNetAmount() {
        BigDecimal net = baseSalary.add(bonus).subtract(deduction);
        this.netAmount = net.signum() < 0 ? BigDecimal.ZERO : net;
    }
}
