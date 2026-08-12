package com.taphoa.shop.shipping;

import com.taphoa.shop.order.Order;
import com.taphoa.shop.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity @Table(name = "order_shipments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class OrderShipment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", unique = true) private Order order;
    @Column(nullable = false, length = 100) private String carrier;
    @Column(name = "tracking_code", length = 100) private String trackingCode;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) @Builder.Default
    private ShipmentStatus status = ShipmentStatus.CREATED;
    @Column(name = "shipping_fee", nullable = false, precision = 12, scale = 2) private BigDecimal shippingFee;
    @Column(name = "estimated_delivery_at") private OffsetDateTime estimatedDeliveryAt;
    @Column(name = "picked_up_at") private OffsetDateTime pickedUpAt;
    @Column(name = "delivered_at") private OffsetDateTime deliveredAt;
    @Column(length = 500) private String note;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "updated_by") private User updatedBy;
    @Column(name = "created_at", nullable = false, updatable = false) private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;
    @PrePersist void create() { var now = OffsetDateTime.now(); if (createdAt == null) createdAt = now; updatedAt = now; }
    @PreUpdate void update() { updatedAt = OffsetDateTime.now(); }
}
