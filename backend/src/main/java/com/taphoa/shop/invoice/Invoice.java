package com.taphoa.shop.invoice;

import com.taphoa.shop.order.Order;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity @Table(name = "invoices")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "invoice_number", nullable = false, unique = true, length = 40) private String invoiceNumber;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", unique = true) private Order order;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal subtotal;
    @Column(name = "discount_amount", nullable = false, precision = 12, scale = 2) private BigDecimal discountAmount;
    @Column(name = "shipping_fee", nullable = false, precision = 12, scale = 2) private BigDecimal shippingFee;
    @Column(name = "tax_amount", nullable = false, precision = 12, scale = 2) private BigDecimal taxAmount;
    @Column(name = "total_amount", nullable = false, precision = 12, scale = 2) private BigDecimal totalAmount;
    @Column(name = "buyer_name", nullable = false, length = 150) private String buyerName;
    @Column(name = "buyer_phone", nullable = false, length = 20) private String buyerPhone;
    @Column(name = "buyer_address", nullable = false, length = 500) private String buyerAddress;
    @Column(name = "issued_at", nullable = false, updatable = false) private OffsetDateTime issuedAt;
    @PrePersist void create() { if (issuedAt == null) issuedAt = OffsetDateTime.now(); }
}
