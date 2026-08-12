package com.taphoa.shop.coupon;

import com.taphoa.shop.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity @Table(name = "coupon_usages")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CouponUsage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "coupon_id") private Coupon coupon;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @Column(name = "order_code", nullable = false, unique = true, length = 30) private String orderCode;
    @Column(name = "used_at", nullable = false, updatable = false) private OffsetDateTime usedAt;
    @Column(name = "released_at") private OffsetDateTime releasedAt;
    @PrePersist void create() { if (usedAt == null) usedAt = OffsetDateTime.now(); }
}
