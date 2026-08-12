package com.taphoa.shop.coupon;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.*;
import com.taphoa.shop.category.Category;
import com.taphoa.shop.product.Product;

@Entity
@Table(name = "coupons")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Coupon {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Luôn lưu chữ HOA để mã không phân biệt hoa/thường khi khách nhập. */
    @Column(nullable = false, length = 50)
    private String code;

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 20)
    private DiscountType discountType;

    @Column(name = "discount_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal discountValue;

    /** Trần số tiền giảm, chỉ áp dụng cho loại PERCENT. */
    @Column(name = "max_discount_amount", precision = 12, scale = 2)
    private BigDecimal maxDiscountAmount;

    @Column(name = "min_order_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal minOrderAmount = BigDecimal.ZERO;

    /** null = không giới hạn số lượt. */
    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "per_customer_limit")
    private Integer perCustomerLimit;

    @Column(name = "first_order_only", nullable = false)
    @Builder.Default
    private Boolean firstOrderOnly = false;

    @ManyToMany
    @JoinTable(name = "coupon_categories", joinColumns = @JoinColumn(name = "coupon_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id"))
    @Builder.Default
    private Set<Category> categories = new HashSet<>();

    @ManyToMany
    @JoinTable(name = "coupon_products", joinColumns = @JoinColumn(name = "coupon_id"),
            inverseJoinColumns = @JoinColumn(name = "product_id"))
    @Builder.Default
    private Set<Product> products = new HashSet<>();

    @Column(name = "used_count", nullable = false)
    @Builder.Default
    private Integer usedCount = 0;

    @Column(name = "starts_at")
    private OffsetDateTime startsAt;

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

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

    // ------------------------------------------------------------------
    // Nghiệp vụ
    // ------------------------------------------------------------------

    public boolean isExhausted() {
        return usageLimit != null && usedCount != null && usedCount >= usageLimit;
    }

    public boolean isExpired() {
        return expiresAt != null && expiresAt.isBefore(OffsetDateTime.now());
    }

    public boolean isNotStartedYet() {
        return startsAt != null && startsAt.isAfter(OffsetDateTime.now());
    }

    /**
     * Số tiền được giảm cho một đơn hàng có giá trị {@code subtotal}.
     *
     * <p>Kết quả không bao giờ vượt quá chính {@code subtotal} — nếu không, đơn hàng
     * có thể ra tổng tiền âm và cửa hàng "trả tiền" cho khách.
     */
    public BigDecimal calculateDiscount(BigDecimal subtotal) {
        BigDecimal discount = discountType == DiscountType.PERCENT
                ? subtotal.multiply(discountValue).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                : discountValue;

        if (discountType == DiscountType.PERCENT && maxDiscountAmount != null) {
            discount = discount.min(maxDiscountAmount);
        }
        return discount.min(subtotal).max(BigDecimal.ZERO);
    }

    public boolean appliesTo(Product product) {
        boolean unrestricted = categories.isEmpty() && products.isEmpty();
        return unrestricted || products.stream().anyMatch(p -> p.getId().equals(product.getId()))
                || categories.stream().anyMatch(c -> c.getId().equals(product.getCategory().getId()));
    }
}
