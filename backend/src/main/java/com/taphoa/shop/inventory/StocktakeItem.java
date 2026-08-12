package com.taphoa.shop.inventory;

import com.taphoa.shop.product.Product;
import jakarta.persistence.*;
import lombok.*;

@Entity @Table(name = "stocktake_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class StocktakeItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "stocktake_id") private Stocktake stocktake;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id") private Product product;
    @Column(name = "expected_quantity", nullable = false) private Integer expectedQuantity;
    @Column(name = "counted_quantity", nullable = false) private Integer countedQuantity;
}
