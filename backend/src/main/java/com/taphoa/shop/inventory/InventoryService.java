package com.taphoa.shop.inventory;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.inventory.dto.InventoryItemResponse;
import com.taphoa.shop.inventory.dto.InventorySummaryResponse;
import com.taphoa.shop.inventory.dto.InventoryMovementResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.product.Product;
import com.taphoa.shop.product.ProductRepository;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;
    private final UserRepository userRepository;

    /**
     * Bảng tồn kho.
     *
     * @param lowStockOnly chỉ lấy sản phẩm sắp hết hoặc đã hết hàng
     * @param includeCost  có trả về giá vốn hay không — chỉ bật cho vai trò QUẢN LÝ
     */
    @Transactional(readOnly = true)
    public PageResponse<InventoryItemResponse> findAll(
            String keyword, boolean lowStockOnly, boolean includeCost, int page, int size
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "stockQuantity"));
        // Chuỗi rỗng = không lọc; xem chú thích trong ProductRepository về lý do không dùng null.
        String search = StringUtils.hasText(keyword) ? keyword.trim() : "";

        Page<Product> result = lowStockOnly
                ? productRepository.findLowStock(search, pageable)
                : productRepository.findForInventory(search, pageable);

        return PageResponse.of(result.map(product -> InventoryItemResponse.from(product, includeCost)));
    }

    @Transactional(readOnly = true)
    public InventorySummaryResponse summary(boolean includeValue) {
        List<Product> products = productRepository.findAll();

        long outOfStock = 0;
        long lowStock = 0;
        long totalQuantity = 0;
        BigDecimal totalValue = BigDecimal.ZERO;

        for (Product product : products) {
            int stock = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
            totalQuantity += stock;

            if (stock <= 0) {
                outOfStock++;
            } else if (stock <= (product.getMinStockQuantity() == null ? 10 : product.getMinStockQuantity())) {
                lowStock++;
            }

            if (includeValue) {
                BigDecimal cost = product.getCostPrice() == null ? BigDecimal.ZERO : product.getCostPrice();
                totalValue = totalValue.add(cost.multiply(BigDecimal.valueOf(stock)));
            }
        }

        return new InventorySummaryResponse(
                products.size(),
                outOfStock,
                lowStock,
                totalQuantity,
                includeValue ? totalValue : null
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<InventoryMovementResponse> movements(Long productId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<InventoryMovement> result = productId == null
                ? movementRepository.findAll(pageable)
                : movementRepository.findByProductId(productId, pageable);
        return PageResponse.of(result.map(InventoryMovementResponse::from));
    }

    @Transactional
    public InventoryItemResponse adjust(Long productId, int newQuantity, String reason, Long actorId) {
        Product product = productRepository.findAllByIdForUpdate(List.of(productId)).stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm"));
        int before = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        int delta = newQuantity - before;
        if (delta == 0) throw new BadRequestException("Số lượng mới không thay đổi");
        product.setStockQuantity(newQuantity);
        productRepository.save(product);
        movementRepository.save(InventoryMovement.builder()
                .product(product).movementType(InventoryMovementType.ADJUSTMENT)
                .quantityDelta(delta).stockBefore(before).stockAfter(newQuantity)
                .referenceType("MANUAL").actor(userRepository.getReferenceById(actorId))
                .reason(reason.trim()).build());
        return InventoryItemResponse.from(product, true);
    }

    @Transactional
    public InventoryItemResponse updateThreshold(Long productId, int threshold) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm"));
        product.setMinStockQuantity(threshold);
        return InventoryItemResponse.from(productRepository.save(product), true);
    }
}
