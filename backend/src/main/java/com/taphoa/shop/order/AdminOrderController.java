package com.taphoa.shop.order;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.order.dto.OrderResponse;
import com.taphoa.shop.order.dto.UpdateOrderStatusRequest;
import com.taphoa.shop.order.dto.OrderStatusHistoryResponse;
import com.taphoa.shop.security.UserPrincipal;
import com.taphoa.shop.payment.PaymentService;
import com.taphoa.shop.payment.dto.PaymentTransactionResponse;
import com.taphoa.shop.payment.dto.PaymentRefundResponse;
import java.util.List;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

/** Quản lý đơn hàng — dành cho nhân viên và quản lý cửa hàng. */
@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
public class AdminOrderController {

    private final OrderService orderService;
    private final PaymentService paymentService;

    @GetMapping
    public PageResponse<OrderResponse> findAll(
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) OrderChannel channel,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return orderService.findAllForAdmin(status, channel, page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse findById(@PathVariable Long id) {
        return orderService.findByIdForAdmin(id);
    }

    @GetMapping("/{id}/payments")
    public List<PaymentTransactionResponse> findPayments(@PathVariable Long id) {
        return paymentService.findTransactionsForOrder(id);
    }

    @GetMapping("/{id}/refunds")
    public List<PaymentRefundResponse> findRefunds(@PathVariable Long id) {
        return paymentService.findRefundsForOrder(id);
    }

    @PostMapping("/{id}/refund")
    @PreAuthorize("hasRole('MANAGER')")
    public PaymentRefundResponse refund(@PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            jakarta.servlet.http.HttpServletRequest request) {
        return paymentService.refund(id, principal.getId(), request.getRemoteAddr());
    }

    @GetMapping("/{id}/history")
    public List<OrderStatusHistoryResponse> findHistory(@PathVariable Long id) {
        return orderService.findStatusHistory(id);
    }

    @PatchMapping("/{id}/status")
    public OrderResponse updateStatus(@AuthenticationPrincipal UserPrincipal principal,
                                      @PathVariable Long id,
                                      @Valid @RequestBody UpdateOrderStatusRequest request) {
        return orderService.updateStatus(id, request.status(), principal.getId());
    }

    /** Chỉ xoá được đơn đã huỷ — xem lý do trong {@code OrderService.deleteOrder}. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        orderService.deleteOrder(id);
        return ResponseEntity.noContent().build();
    }
}
