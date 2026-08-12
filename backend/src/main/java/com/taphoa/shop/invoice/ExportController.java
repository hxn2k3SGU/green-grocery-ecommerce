package com.taphoa.shop.invoice;

import com.taphoa.shop.order.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;

@RestController @RequestMapping("/api/admin/exports") @RequiredArgsConstructor @PreAuthorize("hasRole('MANAGER')")
public class ExportController {
    private final OrderRepository orderRepository;
    @GetMapping(value = "/orders.csv", produces = "text/csv")
    public ResponseEntity<byte[]> orders() {
        StringBuilder csv = new StringBuilder("sep=,\nMã đơn,Kênh,Trạng thái,Thanh toán,Khách hàng,Điện thoại,Tạm tính,Giảm giá,Phí giao,Tổng cộng,Ngày tạo\n");
        for (Order order : orderRepository.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"))) {
            csv.append(cell(order.getOrderCode())).append(',').append(order.getChannel()).append(',')
                    .append(order.getStatus()).append(',').append(order.getPaymentStatus()).append(',')
                    .append(cell(order.getShippingName())).append(',').append(cell(order.getShippingPhone())).append(',')
                    .append(order.getSubtotal()).append(',').append(order.getDiscountAmount()).append(',')
                    .append(order.getShippingFee()).append(',').append(order.getTotal()).append(',')
                    .append(order.getCreatedAt()).append('\n');
        }
        byte[] bom = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
        byte[] data = csv.toString().getBytes(StandardCharsets.UTF_8);
        byte[] output = new byte[bom.length + data.length]; System.arraycopy(bom,0,output,0,bom.length); System.arraycopy(data,0,output,bom.length,data.length);
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=orders.csv").body(output);
    }
    private String cell(String value) {
        if (value == null) return "";
        String safe = value.replace("\"", "\"\"");
        if (safe.startsWith("=") || safe.startsWith("+") || safe.startsWith("-") || safe.startsWith("@")) safe = "'" + safe;
        return "\"" + safe + "\"";
    }
}
