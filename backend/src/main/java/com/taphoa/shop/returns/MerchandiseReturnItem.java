package com.taphoa.shop.returns;

import com.taphoa.shop.order.OrderItem;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity @Table(name = "merchandise_return_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MerchandiseReturnItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "return_id") private MerchandiseReturn merchandiseReturn;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_item_id") private OrderItem orderItem;
    @Column(nullable = false) private Integer quantity;
    @Column(name = "refund_amount", nullable = false, precision = 12, scale = 2) private BigDecimal refundAmount;
}
