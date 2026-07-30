package com.taphoa.shop.order;

import com.taphoa.shop.category.CategoryRepository;
import com.taphoa.shop.order.dto.DashboardStatsResponse;
import com.taphoa.shop.product.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;

    @GetMapping
    public DashboardStatsResponse stats() {
        return new DashboardStatsResponse(
                productRepository.count(),
                categoryRepository.count(),
                orderRepository.count(),
                orderRepository.countByStatus(OrderStatus.PENDING),
                orderRepository.sumTotalByPaymentStatus(PaymentStatus.PAID)
        );
    }
}
