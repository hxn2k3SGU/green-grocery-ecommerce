package com.taphoa.shop.order;

import com.taphoa.shop.coupon.CouponService;
import com.taphoa.shop.coupon.Coupon;
import com.taphoa.shop.product.Product;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.order.dto.OrderResponse;
import com.taphoa.shop.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.List;
import java.time.OffsetDateTime;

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
    @Mock private OrderStatusHistoryRepository statusHistoryRepository;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, productRepository, userRepository, couponService,
                statusHistoryRepository, org.mockito.Mockito.mock(com.taphoa.shop.inventory.InventoryMovementService.class));
    }

    @Test
    void successfulPosPaymentCompletesOrder() {
        Order order = pendingOrder(OrderChannel.POS);
        when(orderRepository.findByOrderCodeForUpdate("POS-1")).thenReturn(Optional.of(order));

        orderService.markPaymentResult("POS-1", true);

        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        verify(orderRepository).save(order);
    }

    @Test
    void successfulOnlinePaymentMovesOrderToProcessing() {
        Order order = pendingOrder(OrderChannel.ONLINE);
        when(orderRepository.findByOrderCodeForUpdate("POS-1")).thenReturn(Optional.of(order));

        orderService.markPaymentResult("POS-1", true);

        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PROCESSING);
    }

    @Test
    void lateFailureCannotDowngradePaidOrder() {
        Order order = pendingOrder(OrderChannel.POS);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.setStatus(OrderStatus.COMPLETED);
        when(orderRepository.findByOrderCodeForUpdate("POS-1")).thenReturn(Optional.of(order));

        orderService.markPaymentResult("POS-1", false);

        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PAID);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.COMPLETED);
        verify(orderRepository, never()).save(order);
    }

    @Test
    void expiredVnpayOrderRestoresStockAndCoupon() {
        OffsetDateTime now = OffsetDateTime.now();
        Product product = Product.builder().id(11L).stockQuantity(3).build();
        Coupon coupon = Coupon.builder().id(5L).build();
        Order order = pendingOrder(OrderChannel.ONLINE);
        order.setId(1L);
        order.setCoupon(coupon);
        order.setPaymentExpiresAt(now.minusMinutes(1));
        order.addItem(OrderItem.builder().product(product).quantity(2).build());
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(productRepository.findAllByIdForUpdate(List.of(11L))).thenReturn(List.of(product));
        when(orderRepository.save(org.mockito.ArgumentMatchers.any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(orderService.expireUnpaidVnpayOrder(1L, now)).isTrue();

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.EXPIRED);
        assertThat(product.getStockQuantity()).isEqualTo(5);
        verify(couponService).release(5L, "POS-1");
    }

    @Test
    void successfulCallbackAfterExpirationRequiresRefund() {
        Order order = pendingOrder(OrderChannel.ONLINE);
        order.setStatus(OrderStatus.CANCELLED);
        order.setPaymentStatus(PaymentStatus.EXPIRED);
        when(orderRepository.findByOrderCodeForUpdate("POS-1")).thenReturn(Optional.of(order));

        orderService.markPaymentResult("POS-1", true);

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.REFUND_PENDING);
    }

    @Test
    void customerCanCancelPaidVnpayBeforeShippingAndRequestRefund() {
        Product product = Product.builder().id(11L).stockQuantity(4).build();
        Order order = pendingOrder(OrderChannel.ONLINE);
        order.setId(1L);
        order.setStatus(OrderStatus.PROCESSING);
        order.setPaymentStatus(PaymentStatus.PAID);
        order.addItem(OrderItem.builder().product(product).quantity(2).build());
        when(orderRepository.findByIdAndUserIdForUpdate(1L, 7L)).thenReturn(Optional.of(order));
        when(productRepository.findAllByIdForUpdate(List.of(11L))).thenReturn(List.of(product));
        when(orderRepository.save(org.mockito.ArgumentMatchers.any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        OrderResponse result = orderService.cancelForCustomer(1L, 7L, "Đổi ý");

        assertThat(result.status()).isEqualTo("CANCELLED");
        assertThat(result.paymentStatus()).isEqualTo("REFUND_PENDING");
        assertThat(result.cancellationReason()).isEqualTo("Đổi ý");
        assertThat(result.cancellationSource()).isEqualTo("CUSTOMER");
        assertThat(product.getStockQuantity()).isEqualTo(6);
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
