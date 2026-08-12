package com.taphoa.shop.invoice;

import com.taphoa.shop.invoice.dto.InvoiceResponse;
import com.taphoa.shop.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor
public class InvoiceController {
    private final InvoiceService service;
    @PostMapping("/api/admin/orders/{orderId}/invoice") @PreAuthorize("hasAnyRole('STAFF','MANAGER')")
    public InvoiceResponse issue(@PathVariable Long orderId) { return service.issue(orderId); }
    @GetMapping("/api/orders/{orderId}/invoice") @PreAuthorize("hasRole('CUSTOMER')")
    public InvoiceResponse customer(@PathVariable Long orderId, @AuthenticationPrincipal UserPrincipal principal) {
        return service.customer(orderId, principal.getId());
    }
    @GetMapping(value = "/api/orders/{orderId}/invoice/print", produces = MediaType.TEXT_HTML_VALUE)
    @PreAuthorize("hasRole('CUSTOMER')")
    public String print(@PathVariable Long orderId, @AuthenticationPrincipal UserPrincipal principal) {
        return service.printable(orderId, principal.getId(), false);
    }
    @GetMapping(value = "/api/admin/orders/{orderId}/invoice/print", produces = MediaType.TEXT_HTML_VALUE)
    @PreAuthorize("hasAnyRole('STAFF','MANAGER')")
    public String adminPrint(@PathVariable Long orderId) { return service.printable(orderId, null, true); }
}
