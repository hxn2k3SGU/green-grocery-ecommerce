package com.taphoa.shop.order;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.coupon.Coupon;
import com.taphoa.shop.coupon.CouponService;
import com.taphoa.shop.order.dto.CreateOrderRequest;
import com.taphoa.shop.order.dto.OrderItemRequest;
import com.taphoa.shop.order.dto.OrderResponse;
import com.taphoa.shop.product.Product;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.user.Role;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final BigDecimal FREE_SHIPPING_THRESHOLD = BigDecimal.valueOf(300_000);
    private static final BigDecimal STANDARD_SHIPPING_FEE = BigDecimal.valueOf(20_000);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CouponService couponService;

    @Transactional
    public OrderResponse createOrder(Long userId, CreateOrderRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy người dùng"));

        // Không chỉ dựa vào controller: đây là ràng buộc nghiệp vụ để mọi nơi gọi service
        // trong tương lai cũng không thể tạo đơn ONLINE cho tài khoản nội bộ.
        if (user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Chỉ tài khoản khách hàng được đặt hàng online");
        }

        Order order = Order.builder()
                .orderCode(generateUniqueOrderCode())
                .user(user)
                .channel(OrderChannel.ONLINE)
                .paymentMethod(request.paymentMethod())
                .shippingName(request.shippingName())
                .shippingPhone(request.shippingPhone())
                .shippingAddress(request.shippingAddress())
                .note(request.note())
                .build();

        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm: " + itemRequest.productId()));

            if (!product.getIsActive()) {
                throw new BadRequestException("Sản phẩm \"" + product.getName() + "\" hiện không còn kinh doanh");
            }
            if (product.getStockQuantity() < itemRequest.quantity()) {
                throw new BadRequestException("Sản phẩm \"" + product.getName() + "\" không đủ hàng trong kho");
            }

            BigDecimal unitPrice = product.getSalePrice() != null ? product.getSalePrice() : product.getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity()));
            subtotal = subtotal.add(lineTotal);

            product.setStockQuantity(product.getStockQuantity() - itemRequest.quantity());
            productRepository.save(product);

            order.addItem(OrderItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .unitPrice(unitPrice)
                    // Chụp lại giá vốn ngay lúc bán. Không tra ngược products.cost_price
                    // khi thống kê, vì giá vốn đổi theo mỗi lần nhập hàng — tra ngược sẽ
                    // làm lợi nhuận của đơn cũ tự nhảy số.
                    .unitCost(product.getCostPrice() == null ? BigDecimal.ZERO : product.getCostPrice())
                    .quantity(itemRequest.quantity())
                    .lineTotal(lineTotal)
                    .build());
        }

        // Mã khuyến mãi: TÍNH LẠI TOÀN BỘ Ở ĐÂY từ subtotal do máy chủ tự cộng.
        // Không bao giờ nhận số tiền giảm từ trình duyệt — nếu tin, khách chỉ cần
        // sửa dữ liệu gửi lên là tự cho mình giảm giá bao nhiêu tuỳ thích.
        BigDecimal discount = BigDecimal.ZERO;
        if (StringUtils.hasText(request.couponCode())) {
            Coupon coupon = couponService.requireUsable(request.couponCode(), subtotal);

            // Chốt một lượt dùng ngay trong cùng giao dịch. Nếu mã vừa bị người khác
            // dùng hết trong lúc khách đang điền form thì dừng lại tại đây.
            if (!couponService.consume(coupon.getId())) {
                throw new BadRequestException("Mã khuyến mãi vừa hết lượt sử dụng, vui lòng thử mã khác");
            }

            discount = coupon.calculateDiscount(subtotal);
            order.setCoupon(coupon);
            order.setCouponCode(coupon.getCode());
        }

        // Phí ship xét trên giá trị hàng TRƯỚC khi giảm giá: dùng mã không nên
        // vô tình làm mất quyền miễn phí vận chuyển mà khách đã đạt được.
        BigDecimal shippingFee = subtotal.compareTo(FREE_SHIPPING_THRESHOLD) >= 0
                ? BigDecimal.ZERO
                : STANDARD_SHIPPING_FEE;

        order.setSubtotal(subtotal);
        order.setDiscountAmount(discount);
        order.setShippingFee(shippingFee);
        order.setTotal(subtotal.subtract(discount).add(shippingFee));

        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse findByIdForUser(Long orderId, Long userId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> findAllForUser(Long userId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Order> orders = orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(orders.map(OrderResponse::from));
    }

    @Transactional(readOnly = true)
    public OrderResponse findByIdForAdmin(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        return OrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> findAllForAdmin(
            OrderStatus status, OrderChannel channel, int page, int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Order> orders;
        if (channel != null && status != null) {
            orders = orderRepository.findByChannelAndStatusOrderByCreatedAtDesc(channel, status, pageable);
        } else if (channel != null) {
            orders = orderRepository.findByChannelOrderByCreatedAtDesc(channel, pageable);
        } else if (status != null) {
            orders = orderRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        } else {
            orders = orderRepository.findAllByOrderByCreatedAtDesc(pageable);
        }

        return PageResponse.of(orders.map(OrderResponse::from));
    }

    /**
     * Đổi trạng thái đơn. Chuyển sang HUỶ sẽ hoàn hàng về kho và trả lại lượt
     * dùng của mã khuyến mãi — xem {@link #cancelOrder}.
     */
    @Transactional
    public OrderResponse updateStatus(Long orderId, OrderStatus status) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));

        if (order.getStatus() == status) {
            return OrderResponse.from(order);
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException(
                    "Đơn đã huỷ không mở lại được — hàng đã hoàn về kho. Hãy lập hoá đơn mới."
            );
        }

        if (status == OrderStatus.CANCELLED && order.getStatus() != OrderStatus.CANCELLED) {
            if (order.getPaymentStatus() == PaymentStatus.PAID) {
                throw new BadRequestException(
                        "Đơn đã thanh toán không thể huỷ trực tiếp. Cần xử lý hoàn tiền trước."
                );
            }
            return cancelOrder(order);
        }

        if (order.getChannel() == OrderChannel.ONLINE
                && order.getPaymentMethod() == PaymentMethod.VNPAY
                && order.getPaymentStatus() != PaymentStatus.PAID
                && status != OrderStatus.PENDING) {
            throw new BadRequestException(
                    "Đơn VNPay chưa thanh toán thành công nên chưa thể chuyển sang trạng thái xử lý."
            );
        }

        // Hoàn thành đơn COD đồng nghĩa nhân viên đã giao hàng và thu tiền từ khách.
        if (order.getChannel() == OrderChannel.ONLINE
                && order.getPaymentMethod() == PaymentMethod.COD
                && status == OrderStatus.COMPLETED) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }

        order.setStatus(status);
        return OrderResponse.from(orderRepository.save(order));
    }

    /**
     * Huỷ đơn và dọn dẹp mọi hệ quả của nó: trả hàng về kho, trả lại lượt dùng
     * của mã khuyến mãi.
     *
     * <p>Nếu chỉ đổi trạng thái mà quên hai việc này thì tồn kho sẽ hụt dần và
     * mã khuyến mãi cạn lượt vì những đơn không bao giờ phát sinh doanh thu.
     */
    private OrderResponse cancelOrder(Order order) {
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            if (product != null) {
                product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
                productRepository.save(product);
            }
        }

        if (order.getCoupon() != null) {
            couponService.release(order.getCoupon().getId());
        }

        order.setStatus(OrderStatus.CANCELLED);
        return OrderResponse.from(orderRepository.save(order));
    }

    /**
     * Xoá hẳn một hoá đơn khỏi hệ thống.
     *
     * <p>Chỉ cho phép với đơn ĐÃ HUỶ. Xoá thẳng một đơn đang hiệu lực sẽ vừa làm
     * hụt tồn kho vừa thổi bay doanh thu khỏi báo cáo mà không để lại dấu vết —
     * quy trình đúng là huỷ trước (hoàn hàng về kho), rồi mới xoá.
     */
    @Transactional
    public void deleteOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));

        if (order.getStatus() != OrderStatus.CANCELLED) {
            throw new BadRequestException(
                    "Chỉ xoá được đơn đã huỷ. Hãy chuyển đơn sang trạng thái Đã huỷ trước "
                            + "để hàng được hoàn về kho."
            );
        }

        orderRepository.delete(order);
    }

    @Transactional
    public void markPaymentResult(String orderCode, boolean success) {
        Order order = orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng: " + orderCode));

        // Return URL và IPN có thể tới theo bất kỳ thứ tự nào. Một callback lỗi đến muộn
        // tuyệt đối không được hạ một giao dịch đã xác nhận PAID xuống FAILED.
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return;
        }

        if (success) {
            order.setPaymentStatus(PaymentStatus.PAID);
            if (order.getChannel() == OrderChannel.POS) {
                // Khách đang đứng tại quầy và nhận hàng ngay sau khi VNPay xác nhận.
                order.setStatus(OrderStatus.COMPLETED);
            } else if (order.getStatus() == OrderStatus.PENDING) {
                order.setStatus(OrderStatus.PROCESSING);
            }
        } else {
            order.setPaymentStatus(PaymentStatus.FAILED);
        }
        orderRepository.save(order);
    }

    public Order getByOrderCodeOrThrow(String orderCode) {
        return orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng: " + orderCode));
    }

    /** Không để private: {@link PosService} dùng lại để đánh mã hoá đơn bán tại quầy. */
    String generateUniqueOrderCode() {
        String datePart = OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String code;
        do {
            int randomPart = 100000 + RANDOM.nextInt(900000);
            code = "DH" + datePart + randomPart;
        } while (orderRepository.existsByOrderCode(code));
        return code;
    }
}
