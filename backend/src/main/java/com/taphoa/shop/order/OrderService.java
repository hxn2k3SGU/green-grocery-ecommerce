package com.taphoa.shop.order;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.coupon.Coupon;
import com.taphoa.shop.coupon.CouponService;
import com.taphoa.shop.inventory.InventoryMovementService;
import com.taphoa.shop.inventory.InventoryMovementType;
import com.taphoa.shop.order.dto.CreateOrderRequest;
import com.taphoa.shop.order.dto.OrderItemRequest;
import com.taphoa.shop.order.dto.OrderResponse;
import com.taphoa.shop.order.dto.OrderStatusHistoryResponse;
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
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_STATUS_TRANSITIONS = Map.of(
            OrderStatus.PENDING, Set.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED),
            OrderStatus.PROCESSING, Set.of(OrderStatus.SHIPPING, OrderStatus.CANCELLED),
            OrderStatus.SHIPPING, Set.of(OrderStatus.COMPLETED),
            OrderStatus.COMPLETED, Set.of(),
            OrderStatus.CANCELLED, Set.of()
    );

    private static final BigDecimal FREE_SHIPPING_THRESHOLD = BigDecimal.valueOf(300_000);
    private static final BigDecimal STANDARD_SHIPPING_FEE = BigDecimal.valueOf(20_000);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final CouponService couponService;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final InventoryMovementService inventoryMovementService;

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
                .paymentExpiresAt(request.paymentMethod() == PaymentMethod.VNPAY
                        ? OffsetDateTime.now().plusMinutes(15) : null)
                .shippingName(request.shippingName())
                .shippingPhone(request.shippingPhone())
                .shippingAddress(request.shippingAddress())
                .note(request.note())
                .build();

        Map<Long, Product> lockedProducts = lockRequestedProducts(request.items());
        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.items()) {
            Product product = java.util.Optional.ofNullable(lockedProducts.get(itemRequest.productId()))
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

            int stockBefore = product.getStockQuantity();
            product.setStockQuantity(stockBefore - itemRequest.quantity());
            productRepository.save(product);
            inventoryMovementService.record(product, InventoryMovementType.SALE_ONLINE,
                    stockBefore, product.getStockQuantity(), "ORDER", order.getOrderCode(), user,
                    "Trừ kho khi khách đặt hàng online");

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
            if (!couponService.consumeForCustomer(coupon, userId, order.getOrderCode())) {
                throw new BadRequestException("Mã khuyến mãi vừa hết lượt sử dụng, vui lòng thử mã khác");
            }

            BigDecimal eligibleSubtotal = order.getItems().stream()
                    .filter(item -> item.getProduct() != null && coupon.appliesTo(item.getProduct()))
                    .map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            if (eligibleSubtotal.signum() <= 0) {
                throw new BadRequestException("Mã khuyến mãi không áp dụng cho sản phẩm trong giỏ hàng");
            }
            discount = coupon.calculateDiscount(eligibleSubtotal);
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

    private Map<Long, Product> lockRequestedProducts(java.util.List<OrderItemRequest> items) {
        java.util.List<Long> ids = items.stream()
                .map(OrderItemRequest::productId)
                .distinct()
                .sorted()
                .toList();
        Map<Long, Product> products = productRepository.findAllByIdForUpdate(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (Long id : ids) {
            if (!products.containsKey(id)) {
                throw new ResourceNotFoundException("Không tìm thấy sản phẩm: " + id);
            }
        }
        return products;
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
        return updateStatus(orderId, status, null);
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, OrderStatus status, Long actorId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));

        if (order.getStatus() == status) {
            return OrderResponse.from(order);
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new BadRequestException(
                    "Đơn đã huỷ không mở lại được — hàng đã hoàn về kho. Hãy lập hoá đơn mới."
            );
        }

        if (!ALLOWED_STATUS_TRANSITIONS.getOrDefault(order.getStatus(), Set.of()).contains(status)) {
            throw new BadRequestException("Không thể chuyển đơn từ " + order.getStatus() + " sang " + status);
        }

        if (status == OrderStatus.CANCELLED && order.getStatus() != OrderStatus.CANCELLED) {
            if (order.getPaymentStatus() == PaymentStatus.PAID) {
                throw new BadRequestException(
                        "Đơn đã thanh toán không thể huỷ trực tiếp. Cần xử lý hoàn tiền trước."
                );
            }
            OrderStatus previous = order.getStatus();
            markCancellation(order, CancellationSource.STAFF, null);
            OrderResponse response = cancelOrder(order);
            recordStatusChange(order, previous, OrderStatus.CANCELLED, OrderStatusChangeSource.STAFF, actorId, null);
            return response;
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

        OrderStatus previous = order.getStatus();
        order.setStatus(status);
        OrderResponse response = OrderResponse.from(orderRepository.save(order));
        recordStatusChange(order, previous, status, OrderStatusChangeSource.STAFF, actorId, null);
        return response;
    }

    /**
     * Huỷ đơn và dọn dẹp mọi hệ quả của nó: trả hàng về kho, trả lại lượt dùng
     * của mã khuyến mãi.
     *
     * <p>Nếu chỉ đổi trạng thái mà quên hai việc này thì tồn kho sẽ hụt dần và
     * mã khuyến mãi cạn lượt vì những đơn không bao giờ phát sinh doanh thu.
     */
    private OrderResponse cancelOrder(Order order) {
        java.util.List<Long> productIds = order.getItems().stream()
                .map(OrderItem::getProduct)
                .filter(java.util.Objects::nonNull)
                .map(Product::getId)
                .distinct()
                .sorted()
                .toList();
        Map<Long, Product> lockedProducts = productIds.isEmpty()
                ? Map.of()
                : productRepository.findAllByIdForUpdate(productIds).stream()
                        .collect(Collectors.toMap(Product::getId, Function.identity()));

        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct() == null ? null : lockedProducts.get(item.getProduct().getId());
            if (product != null) {
                int stockBefore = product.getStockQuantity();
                product.setStockQuantity(stockBefore + item.getQuantity());
                productRepository.save(product);
                inventoryMovementService.record(product, InventoryMovementType.ORDER_CANCELLATION,
                        stockBefore, product.getStockQuantity(), "ORDER", order.getOrderCode(),
                        null, "Hoàn kho do hủy đơn");
            }
        }

        if (order.getCoupon() != null) {
            couponService.release(order.getCoupon().getId(), order.getOrderCode());
        }

        order.setStatus(OrderStatus.CANCELLED);
        return OrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse cancelForCustomer(Long orderId, Long userId, String reason) {
        Order order = orderRepository.findByIdAndUserIdForUpdate(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));

        if (order.getStatus() == OrderStatus.CANCELLED) {
            return OrderResponse.from(order);
        }
        if (order.getStatus() != OrderStatus.PENDING && order.getStatus() != OrderStatus.PROCESSING) {
            throw new BadRequestException("Đơn đã chuyển sang giao hàng nên không thể tự hủy");
        }

        boolean needsRefund = order.getPaymentMethod() == PaymentMethod.VNPAY
                && order.getPaymentStatus() == PaymentStatus.PAID;
        OrderStatus previous = order.getStatus();
        markCancellation(order, CancellationSource.CUSTOMER, reason);
        OrderResponse ignored = cancelOrder(order);
        if (needsRefund) {
            order.setPaymentStatus(PaymentStatus.REFUND_PENDING);
        }
        OrderResponse response = OrderResponse.from(orderRepository.save(order));
        recordStatusChange(order, previous, OrderStatus.CANCELLED, OrderStatusChangeSource.CUSTOMER, userId, reason);
        return response;
    }

    private void markCancellation(Order order, CancellationSource source, String reason) {
        order.setCancelledAt(OffsetDateTime.now());
        order.setCancellationSource(source);
        order.setCancellationReason(StringUtils.hasText(reason) ? reason.trim() : null);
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
        Order order = orderRepository.findByOrderCodeForUpdate(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng: " + orderCode));

        // Return URL và IPN có thể tới theo bất kỳ thứ tự nào. Một callback lỗi đến muộn
        // tuyệt đối không được hạ một giao dịch đã xác nhận PAID xuống FAILED.
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return;
        }

        OrderStatus previous = order.getStatus();
        if (success) {
            // Callback có thể đến sau khi worker đã hết hạn đơn và hoàn hàng.
            // Không mở lại đơn vì tồn kho có thể đã được bán cho khách khác.
            if (order.getStatus() == OrderStatus.CANCELLED
                    && order.getPaymentStatus() == PaymentStatus.EXPIRED) {
                order.setPaymentStatus(PaymentStatus.REFUND_PENDING);
                orderRepository.save(order);
                return;
            }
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
        if (previous != order.getStatus()) {
            recordStatusChange(order, previous, order.getStatus(), OrderStatusChangeSource.PAYMENT, null,
                    success ? "VNPay xác nhận thanh toán thành công" : "VNPay báo giao dịch thất bại");
        }
    }

    /** Hết hạn một đơn VNPay nếu nó vẫn đang chờ khi worker lấy được khóa dòng. */
    @Transactional
    public boolean expireUnpaidVnpayOrder(Long orderId, OffsetDateTime now) {
        Order order = orderRepository.findByIdForUpdate(orderId).orElse(null);
        if (order == null
                || order.getPaymentMethod() != PaymentMethod.VNPAY
                || order.getPaymentStatus() != PaymentStatus.UNPAID
                || order.getStatus() != OrderStatus.PENDING
                || order.getPaymentExpiresAt() == null
                || order.getPaymentExpiresAt().isAfter(now)) {
            return false;
        }
        OrderStatus previous = order.getStatus();
        markCancellation(order, CancellationSource.SYSTEM, "Hết thời hạn thanh toán VNPay");
        cancelOrder(order);
        order.setPaymentStatus(PaymentStatus.EXPIRED);
        orderRepository.save(order);
        recordStatusChange(order, previous, OrderStatus.CANCELLED, OrderStatusChangeSource.SYSTEM, null,
                "Hết thời hạn thanh toán VNPay");
        return true;
    }

    @Transactional(readOnly = true)
    public java.util.List<OrderStatusHistoryResponse> findStatusHistory(Long orderId) {
        if (!orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Không tìm thấy đơn hàng");
        }
        return statusHistoryRepository.findByOrderIdOrderByCreatedAtAsc(orderId).stream()
                .map(OrderStatusHistoryResponse::from)
                .toList();
    }

    private void recordStatusChange(Order order, OrderStatus from, OrderStatus to,
                                    OrderStatusChangeSource source, Long actorId, String note) {
        User actor = actorId == null ? null : userRepository.findById(actorId).orElse(null);
        statusHistoryRepository.save(OrderStatusHistory.builder()
                .order(order).fromStatus(from).toStatus(to).source(source)
                .actor(actor).note(StringUtils.hasText(note) ? note.trim() : null).build());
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
