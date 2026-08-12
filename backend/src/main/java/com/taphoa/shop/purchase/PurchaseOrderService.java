package com.taphoa.shop.purchase;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.product.Product;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.inventory.InventoryMovementService;
import com.taphoa.shop.inventory.InventoryMovementType;
import com.taphoa.shop.purchase.dto.PurchaseOrderItemRequest;
import com.taphoa.shop.purchase.dto.PurchaseOrderRequest;
import com.taphoa.shop.purchase.dto.PurchaseOrderResponse;
import com.taphoa.shop.supplier.Supplier;
import com.taphoa.shop.supplier.SupplierService;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchaseOrderService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final ProductRepository productRepository;
    private final SupplierService supplierService;
    private final UserRepository userRepository;
    private final InventoryMovementService inventoryMovementService;

    @Transactional(readOnly = true)
    public PageResponse<PurchaseOrderResponse> findAll(PurchaseStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<PurchaseOrder> result = status != null
                ? purchaseOrderRepository.findByStatusOrderByCreatedAtDesc(status, pageable)
                : purchaseOrderRepository.findAllByOrderByCreatedAtDesc(pageable);
        return PageResponse.of(result.map(PurchaseOrderResponse::from));
    }

    @Transactional(readOnly = true)
    public PurchaseOrderResponse findById(Long id) {
        return PurchaseOrderResponse.from(getOrThrow(id));
    }

    /** Lập phiếu nhập mới. Phiếu ở trạng thái DRAFT nên CHƯA cộng vào kho. */
    @Transactional
    public PurchaseOrderResponse create(PurchaseOrderRequest request, Long currentUserId) {
        Supplier supplier = supplierService.getOrThrow(request.supplierId());

        PurchaseOrder purchaseOrder = PurchaseOrder.builder()
                .code(generateUniqueCode())
                .supplier(supplier)
                .status(PurchaseStatus.DRAFT)
                .note(trimToNull(request.note()))
                .createdBy(userRepository.findById(currentUserId).orElse(null))
                .build();

        fillItems(purchaseOrder, request);
        return PurchaseOrderResponse.from(purchaseOrderRepository.save(purchaseOrder));
    }

    @Transactional
    public PurchaseOrderResponse update(Long id, PurchaseOrderRequest request) {
        PurchaseOrder purchaseOrder = getOrThrow(id);
        requireDraft(purchaseOrder, "sửa");

        purchaseOrder.setSupplier(supplierService.getOrThrow(request.supplierId()));
        purchaseOrder.setNote(trimToNull(request.note()));
        purchaseOrder.clearItems();
        fillItems(purchaseOrder, request);

        return PurchaseOrderResponse.from(purchaseOrderRepository.save(purchaseOrder));
    }

    /**
     * Nhận hàng vào kho: cộng tồn kho và cập nhật lại giá vốn từng sản phẩm.
     *
     * <p>Đây là điểm duy nhất trong hệ thống làm tăng tồn kho, và cũng là điểm
     * duy nhất thay đổi {@code cost_price}. Phiếu chuyển sang RECEIVED rồi thì
     * bị khoá — nếu cho sửa tiếp thì tồn kho sẽ bị cộng hai lần.
     */
    @Transactional
    public PurchaseOrderResponse receive(Long id) {
        PurchaseOrder purchaseOrder = purchaseOrderRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu nhập"));
        requireDraft(purchaseOrder, "nhận hàng cho");

        java.util.List<Long> productIds = purchaseOrder.getItems().stream()
                .map(item -> item.getProduct().getId())
                .distinct()
                .sorted()
                .toList();
        Map<Long, Product> lockedProducts = productRepository.findAllByIdForUpdate(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        for (PurchaseOrderItem item : purchaseOrder.getItems()) {
            Product product = lockedProducts.get(item.getProduct().getId());
            if (product == null) {
                throw new ResourceNotFoundException("Không tìm thấy sản phẩm: " + item.getProduct().getId());
            }
            int stockBefore = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
            applyStockAndCost(product, item.getQuantity(), item.getUnitCost());
            productRepository.save(product);
            inventoryMovementService.record(product, InventoryMovementType.PURCHASE,
                    stockBefore, product.getStockQuantity(), "PURCHASE_ORDER", purchaseOrder.getCode(),
                    purchaseOrder.getCreatedBy(), "Nhập hàng theo phiếu " + purchaseOrder.getCode());
        }

        purchaseOrder.setStatus(PurchaseStatus.RECEIVED);
        purchaseOrder.setReceivedAt(OffsetDateTime.now());
        return PurchaseOrderResponse.from(purchaseOrderRepository.save(purchaseOrder));
    }

    @Transactional
    public PurchaseOrderResponse cancel(Long id) {
        PurchaseOrder purchaseOrder = getOrThrow(id);
        requireDraft(purchaseOrder, "huỷ");
        purchaseOrder.setStatus(PurchaseStatus.CANCELLED);
        return PurchaseOrderResponse.from(purchaseOrderRepository.save(purchaseOrder));
    }

    @Transactional
    public void delete(Long id) {
        PurchaseOrder purchaseOrder = getOrThrow(id);
        if (purchaseOrder.getStatus() == PurchaseStatus.RECEIVED) {
            throw new BadRequestException(
                    "Phiếu đã nhận hàng nên không xoá được — hàng đã vào kho và giá vốn đã cập nhật theo phiếu này."
            );
        }
        purchaseOrderRepository.delete(purchaseOrder);
    }

    /**
     * Cập nhật tồn kho và giá vốn theo phương pháp BÌNH QUÂN GIA QUYỀN.
     *
     * <pre>
     *   giá vốn mới = (tồn cũ × giá vốn cũ + số nhập × giá nhập) / (tồn cũ + số nhập)
     * </pre>
     *
     * <p>Vì sao không lấy thẳng giá lô mới nhất: nhập 100 hộp giá 10.000đ rồi nhập
     * thêm 1 hộp giá 20.000đ thì toàn bộ 101 hộp trong kho không thể coi là có giá
     * vốn 20.000đ — lợi nhuận báo cáo sẽ sai nghiêm trọng.
     *
     * <p>Trường hợp tồn cũ ≤ 0 thì không có gì để lấy bình quân, giá vốn mới chính
     * là giá của lô này.
     */
    private void applyStockAndCost(Product product, int quantity, BigDecimal unitCost) {
        int oldStock = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        BigDecimal oldCost = product.getCostPrice() == null ? BigDecimal.ZERO : product.getCostPrice();
        int newStock = oldStock + quantity;

        BigDecimal newCost;
        if (oldStock <= 0) {
            newCost = unitCost;
        } else {
            BigDecimal oldValue = oldCost.multiply(BigDecimal.valueOf(oldStock));
            BigDecimal addedValue = unitCost.multiply(BigDecimal.valueOf(quantity));
            newCost = oldValue.add(addedValue)
                    .divide(BigDecimal.valueOf(newStock), 2, RoundingMode.HALF_UP);
        }

        product.setStockQuantity(newStock);
        product.setCostPrice(newCost);
    }

    private void fillItems(PurchaseOrder purchaseOrder, PurchaseOrderRequest request) {
        BigDecimal total = BigDecimal.ZERO;

        for (PurchaseOrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findById(itemRequest.productId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Không tìm thấy sản phẩm: " + itemRequest.productId()));

            // Thành tiền LUÔN do máy chủ tự nhân, không nhận từ trình duyệt.
            BigDecimal lineTotal = itemRequest.unitCost()
                    .multiply(BigDecimal.valueOf(itemRequest.quantity()));
            total = total.add(lineTotal);

            purchaseOrder.addItem(PurchaseOrderItem.builder()
                    .product(product)
                    .productName(product.getName())
                    .quantity(itemRequest.quantity())
                    .unitCost(itemRequest.unitCost())
                    .lineTotal(lineTotal)
                    .build());
        }

        purchaseOrder.setTotalAmount(total);
    }

    private static void requireDraft(PurchaseOrder purchaseOrder, String action) {
        if (purchaseOrder.getStatus() == PurchaseStatus.DRAFT) {
            return;
        }
        String label = purchaseOrder.getStatus() == PurchaseStatus.RECEIVED ? "đã nhận hàng" : "đã huỷ";
        throw new BadRequestException("Phiếu " + label + " nên không " + action + " được nữa");
    }

    private PurchaseOrder getOrThrow(Long id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phiếu nhập"));
    }

    private String generateUniqueCode() {
        String datePart = OffsetDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String code;
        do {
            code = "PN" + datePart + (100000 + RANDOM.nextInt(900000));
        } while (purchaseOrderRepository.existsByCode(code));
        return code;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
