package com.taphoa.shop.inventory;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.inventory.dto.InventoryItemResponse;
import com.taphoa.shop.inventory.dto.InventorySummaryResponse;
import com.taphoa.shop.product.Product;
import com.taphoa.shop.product.ProductRepository;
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
                ? productRepository.findLowStock(search, InventoryItemResponse.LOW_STOCK_THRESHOLD, pageable)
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
            } else if (stock <= InventoryItemResponse.LOW_STOCK_THRESHOLD) {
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
}
