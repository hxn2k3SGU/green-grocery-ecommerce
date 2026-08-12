package com.taphoa.shop.returns;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.inventory.InventoryMovementService;
import com.taphoa.shop.inventory.InventoryMovementType;
import com.taphoa.shop.notification.NotificationService;
import com.taphoa.shop.order.*;
import com.taphoa.shop.product.Product;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.returns.dto.CreateReturnRequest;
import com.taphoa.shop.returns.dto.ReturnResponse;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service @RequiredArgsConstructor
public class ReturnService {
    private final MerchandiseReturnRepository returnRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final InventoryMovementService movementService;
    private final NotificationService notificationService;

    @Transactional
    public ReturnResponse create(Long orderId, Long userId, CreateReturnRequest request) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BadRequestException("Chỉ yêu cầu trả hàng với đơn đã hoàn thành");
        }
        Map<Long, OrderItem> orderItems = order.getItems().stream()
                .collect(Collectors.toMap(OrderItem::getId, Function.identity()));
        Map<Long, Integer> reserved = new HashMap<>();
        for (MerchandiseReturn previous : returnRepository.findByOrderIdAndStatusNot(orderId, ReturnStatus.REJECTED)) {
            for (MerchandiseReturnItem item : previous.getItems()) {
                reserved.merge(item.getOrderItem().getId(), item.getQuantity(), Integer::sum);
            }
        }
        Set<Long> requestedIds = new HashSet<>();
        MerchandiseReturn merchandiseReturn = MerchandiseReturn.builder()
                .returnCode(generateCode()).order(order).reason(request.reason().trim())
                .customerNote(trim(request.note())).build();
        for (CreateReturnRequest.Item requested : request.items()) {
            if (!requestedIds.add(requested.orderItemId())) throw new BadRequestException("Sản phẩm trả bị lặp");
            OrderItem orderItem = orderItems.get(requested.orderItemId());
            if (orderItem == null) throw new BadRequestException("Sản phẩm không thuộc đơn hàng này");
            int remaining = orderItem.getQuantity() - reserved.getOrDefault(orderItem.getId(), 0);
            if (requested.quantity() > remaining) throw new BadRequestException("Số lượng trả vượt quá số đã mua");
            java.math.BigDecimal gross = orderItem.getUnitPrice()
                    .multiply(java.math.BigDecimal.valueOf(requested.quantity()));
            java.math.BigDecimal discountShare = order.getSubtotal().signum() == 0
                    ? java.math.BigDecimal.ZERO
                    : order.getDiscountAmount().multiply(gross).divide(order.getSubtotal(), 0,
                            java.math.RoundingMode.HALF_UP);
            merchandiseReturn.addItem(MerchandiseReturnItem.builder().orderItem(orderItem)
                    .quantity(requested.quantity()).refundAmount(gross.subtract(discountShare)
                            .max(java.math.BigDecimal.ZERO)).build());
        }
        return ReturnResponse.from(returnRepository.save(merchandiseReturn));
    }

    @Transactional(readOnly = true)
    public List<ReturnResponse> findForOrder(Long orderId, Long userId) {
        orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đơn hàng"));
        return returnRepository.findByOrderIdOrderByRequestedAtDesc(orderId).stream().map(ReturnResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<ReturnResponse> findAll(ReturnStatus status, int page, int size) {
        var pageable = PageRequest.of(page, size);
        var result = status == null ? returnRepository.findAll(pageable)
                : returnRepository.findByStatusOrderByRequestedAtDesc(status, pageable);
        return PageResponse.of(result.map(ReturnResponse::from));
    }

    @Transactional
    public ReturnResponse review(Long id, ReturnStatus target, String note, Long actorId) {
        MerchandiseReturn value = returnRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy yêu cầu trả hàng"));
        User actor = userRepository.getReferenceById(actorId);
        if (target == ReturnStatus.APPROVED || target == ReturnStatus.REJECTED) {
            if (value.getStatus() != ReturnStatus.REQUESTED) throw new BadRequestException("Yêu cầu đã được duyệt trước đó");
            value.setStatus(target); value.setStaffNote(trim(note)); value.setReviewedBy(actor);
            value.setReviewedAt(OffsetDateTime.now());
        } else if (target == ReturnStatus.COMPLETED) {
            if (value.getStatus() != ReturnStatus.APPROVED) throw new BadRequestException("Yêu cầu phải được duyệt trước khi nhận hàng");
            restoreStock(value, actor);
            value.setStatus(ReturnStatus.COMPLETED); value.setCompletedAt(OffsetDateTime.now());
            Order order = value.getOrder();
            if (order.getPaymentMethod() == PaymentMethod.VNPAY && order.getPaymentStatus() == PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.REFUND_PENDING);
                orderRepository.save(order);
            }
        } else throw new BadRequestException("Trạng thái xử lý không hợp lệ");
        notificationService.create(value.getOrder().getUser(), "RETURN_" + target.name(),
                "Cập nhật yêu cầu trả hàng", "Yêu cầu " + value.getReturnCode() + " đã chuyển sang " + target,
                "/orders/" + value.getOrder().getId());
        return ReturnResponse.from(returnRepository.save(value));
    }

    private void restoreStock(MerchandiseReturn value, User actor) {
        List<Long> ids = value.getItems().stream().map(item -> item.getOrderItem().getProduct())
                .filter(Objects::nonNull).map(Product::getId).distinct().sorted().toList();
        Map<Long, Product> products = productRepository.findAllByIdForUpdate(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (MerchandiseReturnItem item : value.getItems()) {
            Product original = item.getOrderItem().getProduct();
            if (original == null) continue;
            Product product = products.get(original.getId());
            int before = product.getStockQuantity();
            product.setStockQuantity(before + item.getQuantity());
            productRepository.save(product);
            movementService.record(product, InventoryMovementType.RETURN, before, product.getStockQuantity(),
                    "RETURN", value.getReturnCode(), actor, "Nhận lại hàng trả");
        }
    }

    private String generateCode() {
        return "RT" + OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", java.util.concurrent.ThreadLocalRandom.current().nextInt(1000));
    }
    private String trim(String value) { return value == null || value.isBlank() ? null : value.trim(); }
}
