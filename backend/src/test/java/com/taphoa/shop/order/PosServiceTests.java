package com.taphoa.shop.order;

import com.taphoa.shop.order.dto.OrderItemRequest;
import com.taphoa.shop.order.dto.PosSaleRequest;
import com.taphoa.shop.order.dto.PosSaleResponse;
import com.taphoa.shop.payment.VnpayService;
import com.taphoa.shop.product.Product;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PosServiceTests {

    @Mock private OrderRepository orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderService orderService;
    @Mock private VnpayService vnpayService;

    private PosService posService;

    @BeforeEach
    void setUp() {
        posService = new PosService(orderRepository, productRepository, userRepository, orderService, vnpayService,
                org.mockito.Mockito.mock(com.taphoa.shop.inventory.InventoryMovementService.class));
        when(userRepository.findById(7L)).thenReturn(Optional.of(
                User.builder().id(7L).fullName("Nhân viên").email("staff@example.com").build()
        ));
        when(orderService.generateUniqueOrderCode()).thenReturn("DH20260727000001");
        when(productRepository.findAllByIdForUpdate(List.of(11L))).thenReturn(List.of(
                Product.builder()
                        .id(11L)
                        .name("Sản phẩm")
                        .price(BigDecimal.valueOf(25_000))
                        .costPrice(BigDecimal.valueOf(15_000))
                        .stockQuantity(10)
                        .unit("hộp")
                        .isActive(true)
                        .build()
        ));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(99L);
            return order;
        });
    }

    @Test
    void cashSaleIsPaidAndCompletedImmediately() {
        PosSaleResponse result = posService.createSale(request(PaymentMethod.COD), 7L, "127.0.0.1");

        assertThat(result.paymentUrl()).isNull();
        assertThat(result.order().paymentMethod()).isEqualTo("COD");
        assertThat(result.order().paymentStatus()).isEqualTo("PAID");
        assertThat(result.order().status()).isEqualTo("COMPLETED");
        verify(vnpayService, never()).requireConfigured();
    }

    @Test
    void vnpaySaleStartsUnpaidAndReturnsPaymentUrl() {
        when(vnpayService.buildPaymentUrl(any(Order.class), any())).thenReturn("https://sandbox.vnpayment.vn/pay");

        PosSaleResponse result = posService.createSale(request(PaymentMethod.VNPAY), 7L, "127.0.0.1");

        assertThat(result.paymentUrl()).isEqualTo("https://sandbox.vnpayment.vn/pay");
        assertThat(result.order().paymentMethod()).isEqualTo("VNPAY");
        assertThat(result.order().paymentStatus()).isEqualTo("UNPAID");
        assertThat(result.order().status()).isEqualTo("PENDING");
        verify(vnpayService).requireConfigured();
    }

    private PosSaleRequest request(PaymentMethod paymentMethod) {
        return new PosSaleRequest(
                List.of(new OrderItemRequest(11L, 2)),
                paymentMethod,
                "Khách thử",
                "0900000000",
                null
        );
    }
}
