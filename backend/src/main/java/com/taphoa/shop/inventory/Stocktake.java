package com.taphoa.shop.inventory;

import com.taphoa.shop.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.util.*;

@Entity @Table(name = "stocktakes")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Stocktake {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false, unique = true, length = 30) private String code;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) @Builder.Default private StocktakeStatus status = StocktakeStatus.DRAFT;
    @Column(length = 500) private String note;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_by") private User createdBy;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "completed_by") private User completedBy;
    @Column(name = "created_at", nullable = false, updatable = false) private OffsetDateTime createdAt;
    @Column(name = "completed_at") private OffsetDateTime completedAt;
    @OneToMany(mappedBy = "stocktake", cascade = CascadeType.ALL, orphanRemoval = true) @Builder.Default
    private List<StocktakeItem> items = new ArrayList<>();
    public void addItem(StocktakeItem item) { items.add(item); item.setStocktake(this); }
    @PrePersist void create() { if (createdAt == null) createdAt = OffsetDateTime.now(); }
}
