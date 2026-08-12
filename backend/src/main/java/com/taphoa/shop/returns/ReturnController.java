package com.taphoa.shop.returns;

import com.taphoa.shop.returns.dto.*;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/orders/{orderId}/returns") @RequiredArgsConstructor
@PreAuthorize("hasRole('CUSTOMER')")
public class ReturnController {
    private final ReturnService returnService;
    @PostMapping public ReturnResponse create(@PathVariable Long orderId,
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody CreateReturnRequest request) {
        return returnService.create(orderId, principal.getId(), request);
    }
    @GetMapping public List<ReturnResponse> findAll(@PathVariable Long orderId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return returnService.findForOrder(orderId, principal.getId());
    }
}
