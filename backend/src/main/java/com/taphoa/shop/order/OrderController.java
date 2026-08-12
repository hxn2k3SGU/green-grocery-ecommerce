package com.taphoa.shop.order;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.order.dto.CreateOrderRequest;
import com.taphoa.shop.order.dto.OrderResponse;
import com.taphoa.shop.order.dto.CancelOrderRequest;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class OrderController {

    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<OrderResponse> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(principal.getId(), request));
    }

    @GetMapping
    public PageResponse<OrderResponse> findAll(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return orderService.findAllForUser(principal.getId(), page, size);
    }

    @GetMapping("/{id}")
    public OrderResponse findById(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return orderService.findByIdForUser(id, principal.getId());
    }

    @PatchMapping("/{id}/cancel")
    public OrderResponse cancel(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CancelOrderRequest request
    ) {
        return orderService.cancelForCustomer(id, principal.getId(), request.reason());
    }
}
