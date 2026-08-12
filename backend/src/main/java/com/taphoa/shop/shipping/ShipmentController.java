package com.taphoa.shop.shipping;

import com.taphoa.shop.security.UserPrincipal;
import com.taphoa.shop.shipping.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor
public class ShipmentController {
    private final ShipmentService service;
    @GetMapping("/api/orders/{orderId}/shipment") @PreAuthorize("hasRole('CUSTOMER')")
    public ShipmentResponse customer(@PathVariable Long orderId, @AuthenticationPrincipal UserPrincipal principal) {
        return service.findForCustomer(orderId, principal.getId());
    }
    @GetMapping("/api/admin/orders/{orderId}/shipment") @PreAuthorize("hasAnyRole('STAFF','MANAGER')")
    public ShipmentResponse admin(@PathVariable Long orderId) { return service.findForAdmin(orderId); }
    @PutMapping("/api/admin/orders/{orderId}/shipment") @PreAuthorize("hasAnyRole('STAFF','MANAGER')")
    public ShipmentResponse save(@PathVariable Long orderId, @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ShipmentRequest request) { return service.save(orderId, request, principal.getId()); }
}
