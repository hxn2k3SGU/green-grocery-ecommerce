package com.taphoa.shop.payment;

import com.taphoa.shop.order.Order;
import com.taphoa.shop.order.OrderRepository;
import com.taphoa.shop.order.OrderService;
import com.taphoa.shop.order.PaymentMethod;
import com.taphoa.shop.payment.dto.VnpayReturnResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTests {

    @Mock private OrderRepository orderRepository;
    @Mock private OrderService orderService;
    @Mock private VnpayService vnpayService;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(orderRepository, orderService, vnpayService);
    }

    @Test
    void validReturnConfirmsPayment() {
        Map<String, String> params = successfulParams();
        when(vnpayService.isValidSignature(params)).thenReturn(true);
        when(orderService.getByOrderCodeOrThrow("POS-1")).thenReturn(vnpayOrder());

        VnpayReturnResponse result = paymentService.handleReturn(params);

        assertThat(result.success()).isTrue();
        verify(orderService).markPaymentResult("POS-1", true);
    }

    @Test
    void mismatchedAmountCannotConfirmPayment() {
        Map<String, String> params = successfulParams();
        params.put("vnp_Amount", "4999999");
        when(vnpayService.isValidSignature(params)).thenReturn(true);
        when(orderService.getByOrderCodeOrThrow("POS-1")).thenReturn(vnpayOrder());

        VnpayReturnResponse result = paymentService.handleReturn(params);

        assertThat(result.success()).isFalse();
        assertThat(result.message()).contains("Số tiền");
        verify(orderService, never()).markPaymentResult("POS-1", true);
        verify(orderService, never()).markPaymentResult("POS-1", false);
    }

    @Test
    void gatewayStatusMustAlsoBeSuccessful() {
        Map<String, String> params = successfulParams();
        params.put("vnp_TransactionStatus", "01");
        when(vnpayService.isValidSignature(params)).thenReturn(true);
        when(orderService.getByOrderCodeOrThrow("POS-1")).thenReturn(vnpayOrder());

        VnpayReturnResponse result = paymentService.handleReturn(params);

        assertThat(result.success()).isFalse();
        verify(orderService).markPaymentResult("POS-1", false);
    }

    private Map<String, String> successfulParams() {
        Map<String, String> params = new HashMap<>();
        params.put("vnp_TxnRef", "POS-1");
        params.put("vnp_Amount", "5000000");
        params.put("vnp_ResponseCode", "00");
        params.put("vnp_TransactionStatus", "00");
        params.put("vnp_SecureHash", "valid");
        return params;
    }

    private Order vnpayOrder() {
        return Order.builder()
                .orderCode("POS-1")
                .paymentMethod(PaymentMethod.VNPAY)
                .total(BigDecimal.valueOf(50_000))
                .build();
    }
}
