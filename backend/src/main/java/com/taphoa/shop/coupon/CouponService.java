package com.taphoa.shop.coupon;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.coupon.dto.CouponRequest;
import com.taphoa.shop.coupon.dto.CouponResponse;
import com.taphoa.shop.coupon.dto.ValidateCouponRequest;
import com.taphoa.shop.coupon.dto.ValidateCouponResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.Locale;
import com.taphoa.shop.order.OrderRepository;
import com.taphoa.shop.order.OrderStatus;
import com.taphoa.shop.user.UserRepository;
import com.taphoa.shop.category.CategoryRepository;
import com.taphoa.shop.product.ProductRepository;

@Service
@RequiredArgsConstructor
public class CouponService {

    private final CouponRepository couponRepository;
    private final CouponUsageRepository usageRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    // ------------------------------------------------------------------
    // Dành cho khách hàng
    // ------------------------------------------------------------------

    /** Xem thử mã có dùng được không và giảm được bao nhiêu. */
    @Transactional(readOnly = true)
    public ValidateCouponResponse validate(ValidateCouponRequest request) {
        Coupon coupon = requireUsable(request.code(), request.subtotal());
        BigDecimal discountBase = request.subtotal();
        BigDecimal actualSubtotal = request.subtotal();

        if (request.items() != null && !request.items().isEmpty()) {
            var productIds = request.items().stream().map(ValidateCouponRequest.Item::productId).distinct().toList();
            Map<Long, com.taphoa.shop.product.Product> products = productRepository.findAllById(productIds).stream()
                    .collect(Collectors.toMap(com.taphoa.shop.product.Product::getId, Function.identity()));
            if (products.size() != productIds.size()) {
                throw new BadRequestException("Có sản phẩm trong giỏ hàng không còn tồn tại");
            }

            actualSubtotal = BigDecimal.ZERO;
            discountBase = BigDecimal.ZERO;
            for (var item : request.items()) {
                var product = products.get(item.productId());
                BigDecimal price = product.getSalePrice() != null ? product.getSalePrice() : product.getPrice();
                BigDecimal lineTotal = price.multiply(BigDecimal.valueOf(item.quantity()));
                actualSubtotal = actualSubtotal.add(lineTotal);
                if (coupon.appliesTo(product)) discountBase = discountBase.add(lineTotal);
            }
            requireUsable(request.code(), actualSubtotal);
        } else if (!coupon.getCategories().isEmpty() || !coupon.getProducts().isEmpty()) {
            throw new BadRequestException("Cần thông tin giỏ hàng để kiểm tra phạm vi áp dụng của mã");
        }

        if (discountBase.signum() == 0) {
            throw new BadRequestException("Mã khuyến mãi không áp dụng cho sản phẩm nào trong giỏ hàng");
        }
        BigDecimal discount = coupon.calculateDiscount(discountBase);

        return new ValidateCouponResponse(
                coupon.getCode(),
                coupon.getDescription(),
                discount,
                actualSubtotal.subtract(discount)
        );
    }

    /**
     * Kiểm tra đầy đủ điều kiện của mã. Dùng chung cho cả bước xem thử lẫn bước tạo đơn,
     * để hai nơi không bao giờ áp luật khác nhau.
     *
     * @throws BadRequestException kèm lý do cụ thể bằng tiếng Việt
     */
    @Transactional(readOnly = true)
    public Coupon requireUsable(String rawCode, BigDecimal subtotal) {
        String code = normalize(rawCode);
        if (!StringUtils.hasText(code)) {
            throw new BadRequestException("Vui lòng nhập mã khuyến mãi");
        }

        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new BadRequestException("Mã khuyến mãi không tồn tại"));

        if (!Boolean.TRUE.equals(coupon.getIsActive())) {
            throw new BadRequestException("Mã khuyến mãi đã ngừng áp dụng");
        }
        if (coupon.isNotStartedYet()) {
            throw new BadRequestException("Mã khuyến mãi chưa tới ngày áp dụng");
        }
        if (coupon.isExpired()) {
            throw new BadRequestException("Mã khuyến mãi đã hết hạn");
        }
        if (coupon.isExhausted()) {
            throw new BadRequestException("Mã khuyến mãi đã hết lượt sử dụng");
        }
        if (subtotal.compareTo(coupon.getMinOrderAmount()) < 0) {
            throw new BadRequestException(
                    "Đơn hàng cần đạt tối thiểu " + formatVnd(coupon.getMinOrderAmount()) + " để dùng mã này");
        }

        return coupon;
    }

    /**
     * Ghi nhận một lượt dùng. Trả về false nếu mã vừa bị người khác dùng hết trong
     * lúc khách đang thao tác (tình huống hai người đặt hàng cùng lúc).
     */
    @Transactional
    public boolean consume(Long couponId) {
        return couponRepository.tryConsume(couponId) > 0;
    }

    @Transactional
    public boolean consumeForCustomer(Coupon coupon, Long userId, String orderCode) {
        if (coupon.getPerCustomerLimit() != null
                && usageRepository.countByCouponIdAndUserIdAndReleasedAtIsNull(coupon.getId(), userId)
                    >= coupon.getPerCustomerLimit()) {
            throw new BadRequestException("Bạn đã dùng hết số lượt cho mã khuyến mãi này");
        }
        if (Boolean.TRUE.equals(coupon.getFirstOrderOnly())
                && orderRepository.countByUserId(userId) > 0) {
            throw new BadRequestException("Mã này chỉ áp dụng cho đơn hàng đầu tiên");
        }
        if (couponRepository.tryConsume(coupon.getId()) == 0) return false;
        usageRepository.save(CouponUsage.builder().coupon(coupon)
                .user(userRepository.getReferenceById(userId)).orderCode(orderCode).build());
        return true;
    }

    /** Trả lại lượt dùng khi đơn hàng bị huỷ, để mã không bị hao vì đơn không thành. */
    @Transactional
    public void release(Long couponId) {
        couponRepository.release(couponId);
    }

    @Transactional
    public void release(Long couponId, String orderCode) {
        usageRepository.findByOrderCodeAndReleasedAtIsNull(orderCode)
                .ifPresent(usage -> usage.setReleasedAt(java.time.OffsetDateTime.now()));
        couponRepository.release(couponId);
    }

    // ------------------------------------------------------------------
    // Dành cho quản trị viên
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PageResponse<CouponResponse> findAll(int page, int size) {
        Page<Coupon> result = couponRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size));
        return PageResponse.of(result.map(CouponResponse::from));
    }

    @Transactional(readOnly = true)
    public CouponResponse findById(Long id) {
        return CouponResponse.from(getOrThrow(id));
    }

    @Transactional
    public CouponResponse create(CouponRequest request) {
        String code = normalize(request.code());
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw new BadRequestException("Mã \"" + code + "\" đã tồn tại");
        }

        Coupon coupon = Coupon.builder()
                .code(code)
                .usedCount(0)
                .build();
        apply(coupon, request);

        return CouponResponse.from(couponRepository.save(coupon));
    }

    @Transactional
    public CouponResponse update(Long id, CouponRequest request) {
        Coupon coupon = getOrThrow(id);
        String code = normalize(request.code());

        if (!coupon.getCode().equalsIgnoreCase(code) && couponRepository.existsByCodeIgnoreCase(code)) {
            throw new BadRequestException("Mã \"" + code + "\" đã tồn tại");
        }
        coupon.setCode(code);
        apply(coupon, request);

        return CouponResponse.from(couponRepository.save(coupon));
    }

    @Transactional
    public void delete(Long id) {
        if (!couponRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy mã khuyến mãi");
        }
        couponRepository.deleteById(id);
    }

    // ------------------------------------------------------------------

    private void apply(Coupon coupon, CouponRequest request) {
        DiscountType type = DiscountType.valueOf(request.discountType());

        if (type == DiscountType.PERCENT && request.discountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new BadRequestException("Giảm theo phần trăm không thể vượt quá 100%");
        }

        coupon.setDescription(request.description());
        coupon.setDiscountType(type);
        coupon.setDiscountValue(request.discountValue());
        // Trần số tiền giảm chỉ có ý nghĩa với loại PERCENT — bỏ đi cho loại FIXED
        // để dữ liệu không mâu thuẫn với chính nó.
        coupon.setMaxDiscountAmount(type == DiscountType.PERCENT ? request.maxDiscountAmount() : null);
        coupon.setMinOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : BigDecimal.ZERO);
        coupon.setUsageLimit(request.usageLimit());
        coupon.setPerCustomerLimit(request.perCustomerLimit());
        coupon.setFirstOrderOnly(Boolean.TRUE.equals(request.firstOrderOnly()));
        java.util.List<Long> categoryIds = request.categoryIds() == null ? java.util.List.of()
                : request.categoryIds().stream().distinct().toList();
        java.util.List<Long> productIds = request.productIds() == null ? java.util.List.of()
                : request.productIds().stream().distinct().toList();
        var categories = categoryRepository.findAllById(categoryIds);
        var products = productRepository.findAllById(productIds);
        if (categories.size() != categoryIds.size()) throw new BadRequestException("Có danh mục áp dụng không tồn tại");
        if (products.size() != productIds.size()) throw new BadRequestException("Có sản phẩm áp dụng không tồn tại");
        coupon.getCategories().clear(); coupon.getCategories().addAll(categories);
        coupon.getProducts().clear(); coupon.getProducts().addAll(products);
        coupon.setStartsAt(request.startsAt());
        coupon.setExpiresAt(request.expiresAt());
        coupon.setIsActive(request.isActive() == null || request.isActive());

        if (coupon.getStartsAt() != null && coupon.getExpiresAt() != null
                && !coupon.getStartsAt().isBefore(coupon.getExpiresAt())) {
            throw new BadRequestException("Ngày bắt đầu phải trước ngày kết thúc");
        }
        if (coupon.getUsageLimit() != null && coupon.getUsedCount() != null
                && coupon.getUsageLimit() < coupon.getUsedCount()) {
            throw new BadRequestException(
                    "Giới hạn lượt dùng không được nhỏ hơn số lượt đã dùng (" + coupon.getUsedCount() + ")");
        }
    }

    private Coupon getOrThrow(Long id) {
        return couponRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy mã khuyến mãi"));
    }

    private String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private String formatVnd(BigDecimal amount) {
        return String.format(Locale.of("vi", "VN"), "%,.0fđ", amount);
    }
}
