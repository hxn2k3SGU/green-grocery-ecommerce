package com.taphoa.shop.order;

import com.taphoa.shop.common.exception.BadRequestException;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderStatusServiceTests {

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
    void completingOnlineCodOrderAlsoMarksItPaid() {
        Order order = onlineOrder(PaymentMethod.COD, PaymentStatus.UNPAID);
        order.setStatus(OrderStatus.SHIPPING);
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
        when(orderRepository.save(order)).thenReturn(order);

        var response = orderService.updateStatus(1L, OrderStatus.COMPLETED);

        assertThat(response.status()).isEqualTo("COMPLETED");
        assertThat(response.paymentStatus()).isEqualTo("PAID");
        verify(orderRepository).save(order);
    }

    @Test
    void cannotSkipFromPendingStraightToShipping() {
        Order order = onlineOrder(PaymentMethod.COD, PaymentStatus.UNPAID);
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, OrderStatus.SHIPPING))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Không thể chuyển đơn");

        verify(orderRepository, never()).save(order);
    }

    @Test
    void unpaidOnlineVnpayOrderCannotAdvance() {
        Order order = onlineOrder(PaymentMethod.VNPAY, PaymentStatus.UNPAID);
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, OrderStatus.PROCESSING))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("chưa thanh toán thành công");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        verify(orderRepository, never()).save(order);
    }

    @Test
    void paidOrderCannotBeCancelledWithoutRefund() {
        Order order = onlineOrder(PaymentMethod.VNPAY, PaymentStatus.PAID);
        order.setStatus(OrderStatus.PROCESSING);
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, OrderStatus.CANCELLED))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("hoàn tiền");

        assertThat(order.getStatus()).isEqualTo(OrderStatus.PROCESSING);
        verify(orderRepository, never()).save(order);
    }

    @Test
    void cancelledOrderCannotBeReopened() {
        Order order = onlineOrder(PaymentMethod.COD, PaymentStatus.UNPAID);
        order.setStatus(OrderStatus.CANCELLED);
        when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.updateStatus(1L, OrderStatus.PENDING))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("không mở lại được");

        verify(orderRepository, never()).save(order);
    }

    private Order onlineOrder(PaymentMethod paymentMethod, PaymentStatus paymentStatus) {
        return Order.builder()
                .id(1L)
                .orderCode("ONL-1")
                .channel(OrderChannel.ONLINE)
                .status(OrderStatus.PENDING)
                .paymentMethod(paymentMethod)
                .paymentStatus(paymentStatus)
                .build();
    }
}
