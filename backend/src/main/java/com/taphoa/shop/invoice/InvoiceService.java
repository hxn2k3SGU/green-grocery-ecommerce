package com.taphoa.shop.invoice;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.invoice.dto.InvoiceResponse;
import com.taphoa.shop.order.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

@Service @RequiredArgsConstructor
public class InvoiceService {
    private final InvoiceRepository repository;
    private final OrderRepository orderRepository;

    @Transactional
    public InvoiceResponse issue(Long orderId) {
        return repository.findByOrderId(orderId).map(InvoiceResponse::from).orElseGet(() -> {
            Order order = orderRepository.findById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
            if (order.getStatus() != OrderStatus.COMPLETED || order.getPaymentStatus() != PaymentStatus.PAID) {
                throw new BadRequestException("Chỉ phát hành hóa đơn cho đơn đã hoàn thành và thanh toán");
            }
            Invoice invoice = Invoice.builder().invoiceNumber(number(order)).order(order)
                    .subtotal(order.getSubtotal()).discountAmount(order.getDiscountAmount())
                    .shippingFee(order.getShippingFee()).taxAmount(BigDecimal.ZERO).totalAmount(order.getTotal())
                    .buyerName(order.getShippingName()).buyerPhone(order.getShippingPhone())
                    .buyerAddress(order.getShippingAddress()).build();
            return InvoiceResponse.from(repository.save(invoice));
        });
    }

    @Transactional(readOnly = true)
    public InvoiceResponse customer(Long orderId, Long userId) {
        return repository.findByOrderIdAndOrderUserId(orderId, userId).map(InvoiceResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Hóa đơn chưa được phát hành"));
    }

    @Transactional(readOnly = true)
    public String printable(Long orderId, Long userId, boolean admin) {
        Invoice invoice = (admin ? repository.findByOrderId(orderId) : repository.findByOrderIdAndOrderUserId(orderId, userId))
                .orElseThrow(() -> new ResourceNotFoundException("Hóa đơn chưa được phát hành"));
        Order order = invoice.getOrder();
        StringBuilder rows = new StringBuilder();
        for (OrderItem item : order.getItems()) rows.append("<tr><td>").append(escape(item.getProductName()))
                .append("</td><td>").append(item.getQuantity()).append("</td><td>").append(item.getUnitPrice())
                .append("</td><td>").append(item.getLineTotal()).append("</td></tr>");
        return "<!doctype html><html lang='vi'><meta charset='utf-8'><title>Hóa đơn " + escape(invoice.getInvoiceNumber())
                + "</title><style>body{font-family:Arial;max-width:800px;margin:30px auto}table{width:100%;border-collapse:collapse}td,th{border:1px solid #ddd;padding:8px}.right{text-align:right}@media print{button{display:none}}</style>"
                + "<button onclick='print()'>In hóa đơn</button><h1>TẠP HÓA XANH</h1><h2>HÓA ĐƠN " + escape(invoice.getInvoiceNumber())
                + "</h2><p>Đơn hàng: " + escape(order.getOrderCode()) + "</p><p>Khách hàng: " + escape(invoice.getBuyerName())
                + " — " + escape(invoice.getBuyerPhone()) + "</p><p>Địa chỉ: " + escape(invoice.getBuyerAddress())
                + "</p><table><thead><tr><th>Sản phẩm</th><th>SL</th><th>Đơn giá</th><th>Thành tiền</th></tr></thead><tbody>"
                + rows + "</tbody></table><h3 class='right'>Tổng thanh toán: " + invoice.getTotalAmount() + " VND</h3></html>";
    }
    private String number(Order order) { return "HD" + OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")) + "-" + order.getOrderCode(); }
    private String escape(String value) { return value == null ? "" : value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;"); }
}
