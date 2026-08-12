package com.taphoa.shop.order;

import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.order.dto.OrderItemRequest;
import com.taphoa.shop.order.dto.OrderResponse;
import com.taphoa.shop.order.dto.PosProductResponse;
import com.taphoa.shop.order.dto.PosSaleRequest;
import com.taphoa.shop.order.dto.PosSaleResponse;
import com.taphoa.shop.payment.VnpayService;
import com.taphoa.shop.inventory.InventoryMovementService;
import com.taphoa.shop.inventory.InventoryMovementType;
import com.taphoa.shop.product.Product;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Bán hàng tại quầy — chức năng của vai trò NHÂN VIÊN.
 *
 * <p>Khác đơn online ở ba điểm: không có phí vận chuyển, khách nhận hàng tại chỗ,
 * và không gắn với tài khoản khách hàng nào. Tiền mặt hoàn tất ngay; VNPay chờ
 * cổng thanh toán xác nhận rồi mới chuyển sang COMPLETED + PAID.
 */
@Service
@RequiredArgsConstructor
public class PosService {

    private static final String WALK_IN_CUSTOMER = "Khách lẻ";
    private static final String AT_STORE_ADDRESS = "Mua trực tiếp tại cửa hàng";
    private static final int SEARCH_LIMIT = 40;

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final OrderService orderService;
    private final VnpayService vnpayService;
    private final InventoryMovementService inventoryMovementService;

    /** Tìm sản phẩm để thêm vào hoá đơn. Bỏ trống từ khoá thì trả về danh sách đầu. */
    @Transactional(readOnly = true)
    public List<PosProductResponse> searchProducts(String keyword) {
        // Chuỗi rỗng = lấy tất cả; xem chú thích trong ProductRepository về lý do không dùng null.
        String search = StringUtils.hasText(keyword) ? keyword.trim() : "";
        return productRepository.searchForPos(search, PageRequest.of(0, SEARCH_LIMIT))
                .stream()
                .map(PosProductResponse::from)
                .toList();
    }

    @Transactional
    public PosSaleResponse createSale(PosSaleRequest request, Long staffUserId, String ipAddress) {
        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài khoản nhân viên"));

        boolean vnpay = request.paymentMethod() == PaymentMethod.VNPAY;
        if (vnpay) {
            // Kiểm tra trước khi trừ tồn kho để cấu hình thiếu không tạo ra hoá đơn dở dang.
            vnpayService.requireConfigured();
        }

        Order order = Order.builder()
                .orderCode(orderService.generateUniqueOrderCode())
                .channel(OrderChannel.POS)
                .createdBy(staff)
                // Tiền mặt hoàn tất ngay; VNPay chỉ hoàn tất sau callback/IPN hợp lệ.
                .status(vnpay ? OrderStatus.PENDING : OrderStatus.COMPLETED)
                .paymentStatus(vnpay ? PaymentStatus.UNPAID : PaymentStatus.PAID)
                .paymentExpiresAt(vnpay ? java.time.OffsetDateTime.now().plusMinutes(15) : null)
                // COD được hiển thị là "Tiền mặt" khi channel = POS.
                .paymentMethod(request.paymentMethod())
                .shippingName(StringUtils.hasText(request.customerName())
                        ? request.customerName().trim() : WALK_IN_CUSTOMER)
                .shippingPhone(StringUtils.hasText(request.customerPhone())
                        ? request.customerPhone().trim() : "-")
                .shippingAddress(AT_STORE_ADDRESS)
                .note(StringUtils.hasText(request.note()) ? request.note().trim() : null)
                .build();

        Map<Long, Product> lockedProducts = lockRequestedProducts(request.items());
        BigDecimal subtotal = BigDecimal.ZERO;

        for (OrderItemRequest itemRequest : request.items()) {
            Product product = java.util.Optional.ofNullable(lockedProducts.get(itemRequest.productId()))
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Không tìm thấy sản phẩm: " + itemRequest.productId()));

            if (!product.getIsActive()) {
                throw new BadRequestException("Sản phẩm \"" + product.getName() + "\" hiện không còn kinh doanh");
            }
            if (product.getStockQuantity() < itemRequest.quantity()) {
                throw new BadRequestException(
                        "Sản phẩm \"" + product.getName() + "\" chỉ còn "
                                + product.getStockQuantity() + " " + product.getUnit()
                );
            }

            // Giá LUÔN lấy từ cơ sở dữ liệu, không nhận từ máy tính tiền —
            // nếu tin dữ liệu gửi lên thì sửa vài dòng JSON là bán được giá 0đ.
            BigDecimal unitPrice = product.getSalePrice() != null ? product.getSalePrice() : product.getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity()));
            subtotal = subtotal.add(lineTotal);

            int stockBefore = product.getStockQuantity();
            product.setStockQuantity(stockBefore - itemRequest.quantity());
            productRepository.save(product);
            inventoryMovementService.record(product, InventoryMovementType.SALE_POS,
                    stockBefore, product.getStockQuantity(), "ORDER", order.getOrderCode(), staff,
                    "Trừ kho khi bán tại quầy");

            order.addItem(OrderItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .unitPrice(unitPrice)
                    // Chụp giá vốn để thống kê lợi nhuận về sau vẫn đúng
                    // dù giá vốn có thay đổi qua các lần nhập hàng.
                    .unitCost(product.getCostPrice() == null ? BigDecimal.ZERO : product.getCostPrice())
                    .quantity(itemRequest.quantity())
                    .lineTotal(lineTotal)
                    .build());
        }

        order.setSubtotal(subtotal);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setShippingFee(BigDecimal.ZERO);
        order.setTotal(subtotal);

        Order saved = orderRepository.save(order);
        String paymentUrl = vnpay ? vnpayService.buildPaymentUrl(saved, ipAddress) : null;
        return new PosSaleResponse(OrderResponse.from(saved), paymentUrl);
    }

    private Map<Long, Product> lockRequestedProducts(List<OrderItemRequest> items) {
        List<Long> ids = items.stream()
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
}
