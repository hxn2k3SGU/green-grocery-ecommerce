package com.taphoa.shop.inventory;

import com.taphoa.shop.product.Product;
import com.taphoa.shop.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "inventory_movements")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class InventoryMovement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 30)
    private InventoryMovementType movementType;
    @Column(name = "quantity_delta", nullable = false)
    private Integer quantityDelta;
    @Column(name = "stock_before", nullable = false)
    private Integer stockBefore;
    @Column(name = "stock_after", nullable = false)
    private Integer stockAfter;
    @Column(name = "reference_type", length = 30)
    private String referenceType;
    @Column(name = "reference_code", length = 100)
    private String referenceCode;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;
    @Column(nullable = false, length = 500)
    private String reason;
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    @PrePersist void onCreate() { if (createdAt == null) createdAt = OffsetDateTime.now(); }
}
