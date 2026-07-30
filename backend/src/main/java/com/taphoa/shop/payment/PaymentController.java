package com.taphoa.shop.payment;

import com.taphoa.shop.payment.dto.CreatePaymentUrlRequest;
import com.taphoa.shop.payment.dto.CreatePaymentUrlResponse;
import com.taphoa.shop.payment.dto.VnpayReturnResponse;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/payments/vnpay")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/create-url")
    @PreAuthorize("hasRole('CUSTOMER')")
    public CreatePaymentUrlResponse createUrl(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreatePaymentUrlRequest request,
            HttpServletRequest httpRequest
    ) {
        String ip = resolveClientIp(httpRequest);
        String url = paymentService.createPaymentUrl(request.orderId(), principal.getId(), ip);
        return new CreatePaymentUrlResponse(url);
    }

    @GetMapping("/return")
    public VnpayReturnResponse handleReturn(@RequestParam Map<String, String> params) {
        return paymentService.handleReturn(params);
    }

    @GetMapping("/ipn")
    public Map<String, String> handleIpn(@RequestParam Map<String, String> params) {
        return paymentService.handleIpn(params);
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
