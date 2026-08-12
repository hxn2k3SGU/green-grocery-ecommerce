package com.taphoa.shop.payment;

import com.taphoa.shop.order.Order;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(name = "payment_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(nullable = false, length = 20)
    @Builder.Default
    private String provider = "VNPAY";

    @Column(name = "gateway_transaction_no", length = 100)
    private String gatewayTransactionNo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentTransactionStatus status;

    @Column(name = "response_code", length = 20)
    private String responseCode;

    @Column(name = "gateway_status", length = 20)
    private String gatewayStatus;

    @Column(name = "bank_code", length = 50)
    private String bankCode;

    @Column(name = "card_type", length = 50)
    private String cardType;

    @Column(name = "paid_at")
    private OffsetDateTime paidAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "first_callback_source", nullable = false, length = 20)
    private PaymentCallbackSource firstCallbackSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_callback_source", nullable = false, length = 20)
    private PaymentCallbackSource lastCallbackSource;

    @Column(name = "callback_count", nullable = false)
    @Builder.Default
    private Integer callbackCount = 1;

    @Column(name = "received_at", nullable = false, updatable = false)
    private OffsetDateTime receivedAt;

    @Column(name = "last_received_at", nullable = false)
    private OffsetDateTime lastReceivedAt;

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        if (receivedAt == null) receivedAt = now;
        if (lastReceivedAt == null) lastReceivedAt = now;
    }
}
