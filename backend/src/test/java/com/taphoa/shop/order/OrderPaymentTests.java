package com.taphoa.shop.order;

import com.taphoa.shop.coupon.CouponService;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderPaymentTests {

    @Mock private OrderRepository orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private CouponService couponService;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, productRepository, userRepository, couponService);
    }

    @Test
    void successfulPosPaymentCompletesOrder() {
        Order order = pendingOrder(OrderChannel.POS);
        when(orderRepository.findByOrderCode("POS-1")).thenReturn(Optional.of(order));

        orderService.markPaymentResult("POS-1", true);

        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        verify(orderRepository).save(order);
    }

    @Test
    void successfulOnlinePaymentMovesOrderToProcessing() {
        Order order = pendingOrder(OrderChannel.ONLINE);
        when(orderRepository.findByOrderCode("POS-1")).thenReturn(Optional.of(order));

        orderService.markPaymentResult("POS-1", true);

        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PROCESSING);
    }

    @Test
    void lateFailureCannotDowngradePaidOrder() {
        Order order = pendingOrder(OrderChannel.POS);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setStatus(OrderStatus.COMPLETED);
        when(orderRepository.findByOrderCode("POS-1")).thenReturn(Optional.of(order));

        orderService.markPaymentResult("POS-1", false);

        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        verify(orderRepository, never()).save(order);
    }

    private Order pendingOrder(OrderChannel channel) {
        return Order.builder()
                .orderCode("POS-1")
                .channel(channel)
                .status(OrderStatus.PENDING)
                .paymentMethod(PaymentMethod.VNPAY)
                .paymentStatus(PaymentStatus.UNPAID)
                .build();
    }
}
