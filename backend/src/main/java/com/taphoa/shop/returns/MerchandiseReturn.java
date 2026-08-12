package com.taphoa.shop.returns;

import com.taphoa.shop.order.Order;
import com.taphoa.shop.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity @Table(name = "merchandise_returns")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MerchandiseReturn {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "return_code", nullable = false, unique = true, length = 30) private String returnCode;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id") private Order order;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) @Builder.Default
    private ReturnStatus status = ReturnStatus.REQUESTED;
    @Column(nullable = false, length = 500) private String reason;
    @Column(name = "customer_note", length = 500) private String customerNote;
    @Column(name = "staff_note", length = 500) private String staffNote;
    @Column(name = "requested_at", nullable = false, updatable = false) private OffsetDateTime requestedAt;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "reviewed_by") private User reviewedBy;
    @Column(name = "reviewed_at") private OffsetDateTime reviewedAt;
    @Column(name = "completed_at") private OffsetDateTime completedAt;
    @OneToMany(mappedBy = "merchandiseReturn", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default private List<MerchandiseReturnItem> items = new ArrayList<>();
    public void addItem(MerchandiseReturnItem item) { items.add(item); item.setMerchandiseReturn(this); }
    @PrePersist void onCreate() { if (requestedAt == null) requestedAt = OffsetDateTime.now(); }
}
