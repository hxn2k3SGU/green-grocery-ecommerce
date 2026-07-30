package com.taphoa.shop.order;

import com.taphoa.shop.order.dto.OrderResponse;
import com.taphoa.shop.order.dto.PosProductResponse;
import com.taphoa.shop.order.dto.PosSaleRequest;
import com.taphoa.shop.order.dto.PosSaleResponse;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Bán hàng tại quầy — chỉ vai trò NHÂN VIÊN. */
@RestController
@RequestMapping("/api/admin/pos")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STAFF')")
public class AdminPosController {

    private final PosService posService;

    @GetMapping("/products")
    public List<PosProductResponse> searchProducts(@RequestParam(required = false) String keyword) {
        return posService.searchProducts(keyword);
    }

    @PostMapping("/sales")
    public ResponseEntity<PosSaleResponse> createSale(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody PosSaleRequest request,
            HttpServletRequest httpRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(posService.createSale(request, principal.getId(), resolveClientIp(httpRequest)));
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        String remote = request.getRemoteAddr();
        return "0:0:0:0:0:0:0:1".equals(remote) ? "127.0.0.1" : remote;
    }
}
