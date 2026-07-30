package com.taphoa.shop.payment;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.order.Order;
import com.taphoa.shop.order.OrderChannel;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VnpayServiceTests {

    private static final String CUSTOMER_RETURN = "http://localhost:3000/checkout/vnpay-return";
    private static final String POS_RETURN = "http://localhost:3000/admin/pos/vnpay-return";

    @Test
    void posOrderUsesDedicatedReturnUrl() {
        VnpayService service = configuredService();
        Order order = Order.builder()
                .orderCode("POS-1")
                .channel(OrderChannel.POS)
                .total(BigDecimal.valueOf(50_000))
                .build();

        String url = service.buildPaymentUrl(order, "127.0.0.1");

        assertThat(url).contains("vnp_ReturnUrl=" + URLEncoder.encode(POS_RETURN, StandardCharsets.UTF_8));
        assertThat(url).doesNotContain(URLEncoder.encode(CUSTOMER_RETURN, StandardCharsets.UTF_8));
    }

    @Test
    void missingMerchantCredentialsAreRejected() {
        VnpayService service = new VnpayService(
                "", "", "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html", CUSTOMER_RETURN, POS_RETURN
        );

        assertThatThrownBy(service::requireConfigured)
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("VNPay chưa được cấu hình");
    }

    private VnpayService configuredService() {
        return new VnpayService(
                "TESTCODE",
                "0123456789abcdef0123456789abcdef",
                "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html",
                CUSTOMER_RETURN,
                POS_RETURN
        );
    }
}
