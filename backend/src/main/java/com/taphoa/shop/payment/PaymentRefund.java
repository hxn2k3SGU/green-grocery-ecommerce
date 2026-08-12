package com.taphoa.shop.payment;

import com.taphoa.shop.order.Order;
import com.taphoa.shop.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "payment_refunds")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PaymentRefund {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id") private Order order;
    @Column(name = "request_id", nullable = false, unique = true, length = 50) private String requestId;
    @Column(name = "gateway_transaction_no", nullable = false, length = 100) private String gatewayTransactionNo;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private PaymentRefundStatus status;
    @Column(name = "response_code", length = 20) private String responseCode;
    @Column(name = "gateway_message", length = 500) private String gatewayMessage;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "requested_by") private User requestedBy;
    @Column(name = "requested_at", nullable = false, updatable = false) private OffsetDateTime requestedAt;
    @Column(name = "completed_at") private OffsetDateTime completedAt;
    @PrePersist void onCreate() { if (requestedAt == null) requestedAt = OffsetDateTime.now(); }
}
