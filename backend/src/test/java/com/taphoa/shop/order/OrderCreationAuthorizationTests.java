package com.taphoa.shop.order;

import com.taphoa.shop.coupon.CouponService;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.user.Role;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderCreationAuthorizationTests {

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

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"STAFF", "MANAGER"})
    void backOfficeAccountCannotCreateOnlineOrder(Role role) {
        User internalUser = User.builder().id(7L).role(role).build();
        when(userRepository.findById(7L)).thenReturn(Optional.of(internalUser));

        assertThatThrownBy(() -> orderService.createOrder(7L, null))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Chỉ tài khoản khách hàng được đặt hàng online");

        // Việc từ chối phải xảy ra trước khi trừ kho, dùng coupon hoặc ghi đơn.
        verifyNoInteractions(productRepository, couponService, orderRepository);
    }
}
