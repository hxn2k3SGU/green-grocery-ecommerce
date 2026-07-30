package com.taphoa.shop.purchase;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.purchase.dto.PurchaseOrderRequest;
import com.taphoa.shop.purchase.dto.PurchaseOrderResponse;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Quản lý sản phẩm nhập (phiếu nhập hàng) — chỉ vai trò QUẢN LÝ. */
@RestController
@RequestMapping("/api/admin/purchases")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANAGER')")
public class AdminPurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @GetMapping
    public PageResponse<PurchaseOrderResponse> findAll(
            @RequestParam(required = false) PurchaseStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return purchaseOrderService.findAll(status, page, size);
    }

    @GetMapping("/{id}")
    public PurchaseOrderResponse findById(@PathVariable Long id) {
        return purchaseOrderService.findById(id);
    }

    @PostMapping
    public ResponseEntity<PurchaseOrderResponse> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PurchaseOrderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(purchaseOrderService.create(request, principal.getId()));
    }

    @PutMapping("/{id}")
    public PurchaseOrderResponse update(
            @PathVariable Long id,
            @Valid @RequestBody PurchaseOrderRequest request
    ) {
        return purchaseOrderService.update(id, request);
    }

    /** Nhận hàng vào kho — cộng tồn kho và cập nhật giá vốn. */
    @PatchMapping("/{id}/receive")
    public PurchaseOrderResponse receive(@PathVariable Long id) {
        return purchaseOrderService.receive(id);
    }

    @PatchMapping("/{id}/cancel")
    public PurchaseOrderResponse cancel(@PathVariable Long id) {
        return purchaseOrderService.cancel(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        purchaseOrderService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
