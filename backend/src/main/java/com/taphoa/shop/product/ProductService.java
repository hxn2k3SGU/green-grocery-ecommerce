package com.taphoa.shop.product;

import com.taphoa.shop.category.Category;
import com.taphoa.shop.category.CategoryRepository;
import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.SlugUtils;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.product.dto.AdminProductResponse;
import com.taphoa.shop.product.dto.ProductDetailResponse;
import com.taphoa.shop.product.dto.ProductRequest;
import com.taphoa.shop.product.dto.ProductSummaryResponse;
import com.taphoa.shop.inventory.InventoryMovementService;
import com.taphoa.shop.inventory.InventoryMovementType;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final InventoryMovementService inventoryMovementService;

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> search(
            String categorySlug, BigDecimal minPrice, BigDecimal maxPrice,
            String keyword, Boolean featured, String sort, int page, int size
    ) {
        Specification<Product> spec = Specification.allOf(
                ProductSpecifications.isActive(),
                ProductSpecifications.categorySlugEquals(categorySlug),
                ProductSpecifications.priceGreaterThanOrEqual(minPrice),
                ProductSpecifications.priceLessThanOrEqual(maxPrice),
                ProductSpecifications.nameContains(keyword),
                ProductSpecifications.isFeatured(featured)
        );

        PageRequest pageRequest = PageRequest.of(page, size, resolveSort(sort));
        Page<Product> result = productRepository.findAll(spec, pageRequest);
        return PageResponse.of(result.map(ProductSummaryResponse::from));
    }

    @Transactional(readOnly = true)
    public List<ProductSummaryResponse> findFeatured() {
        return productRepository.findTop8ByIsFeaturedTrueAndIsActiveTrueOrderByCreatedAtDesc().stream()
                .map(ProductSummaryResponse::from)
                .toList();
    }

    // Khu quản trị dùng AdminProductResponse (có giá vốn), khác với DTO công khai.
    @Transactional(readOnly = true)
    public PageResponse<AdminProductResponse> findAllForAdmin(String keyword, int page, int size) {
        Specification<Product> spec = Specification.allOf(
                ProductSpecifications.nameContains(keyword)
        );
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Product> result = productRepository.findAll(spec, pageRequest);
        return PageResponse.of(result.map(AdminProductResponse::from));
    }

    @Transactional(readOnly = true)
    public AdminProductResponse findByIdForAdmin(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm: " + id));
        return AdminProductResponse.from(product);
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse findBySlug(String slug) {
        Product product = productRepository.findBySlugAndIsActiveTrue(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm: " + slug));
        return ProductDetailResponse.from(product);
    }

    @Transactional
    public ProductDetailResponse create(ProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục: " + request.categoryId()));

        Product product = Product.builder()
                .name(request.name())
                .slug(generateUniqueSlug(request.name()))
                .description(request.description())
                .price(request.price())
                .salePrice(request.salePrice())
                .costPrice(request.costPrice() != null ? request.costPrice() : BigDecimal.ZERO)
                .sku(StringUtils.hasText(request.sku()) ? request.sku() : null)
                .stockQuantity(request.stockQuantity())
                .unit(request.unit())
                .category(category)
                .thumbnailUrl(request.thumbnailUrl())
                .isFeatured(Boolean.TRUE.equals(request.isFeatured()))
                .isActive(request.isActive() == null || request.isActive())
                .build();

        applyImages(product, request.images());
        validateSalePrice(product);

        Product saved = productRepository.save(product);
        inventoryMovementService.record(saved, InventoryMovementType.INITIAL, 0, saved.getStockQuantity(),
                "PRODUCT", String.valueOf(saved.getId()), null, "Tồn kho khởi tạo sản phẩm");
        return ProductDetailResponse.from(saved);
    }

    @Transactional
    public ProductDetailResponse update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy sản phẩm: " + id));

        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy danh mục: " + request.categoryId()));

        product.setName(request.name());
        product.setDescription(request.description());
        product.setPrice(request.price());
        product.setSalePrice(request.salePrice());
        // Bỏ trống giá vốn thì giữ nguyên giá trị cũ — giá vốn do phiếu nhập hàng
        // tính theo bình quân gia quyền, sửa sản phẩm không được vô tình xoá nó về 0.
        if (request.costPrice() != null) {
            product.setCostPrice(request.costPrice());
        }
        product.setSku(StringUtils.hasText(request.sku()) ? request.sku() : null);
        int stockBefore = product.getStockQuantity() == null ? 0 : product.getStockQuantity();
        product.setStockQuantity(request.stockQuantity());
        product.setUnit(request.unit());
        product.setCategory(category);
        product.setThumbnailUrl(request.thumbnailUrl());
        product.setIsFeatured(Boolean.TRUE.equals(request.isFeatured()));
        product.setIsActive(request.isActive() == null || request.isActive());

        product.clearImages();
        applyImages(product, request.images());
        validateSalePrice(product);

        Product saved = productRepository.save(product);
        inventoryMovementService.record(saved, InventoryMovementType.ADJUSTMENT,
                stockBefore, saved.getStockQuantity(), "PRODUCT", String.valueOf(saved.getId()), null,
                "Điều chỉnh từ biểu mẫu sản phẩm");
        return ProductDetailResponse.from(saved);
    }

    @Transactional
    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy sản phẩm: " + id);
        }
        productRepository.deleteById(id);
    }

    private void applyImages(Product product, List<String> imageUrls) {
        if (imageUrls == null) {
            return;
        }
        int order = 0;
        for (String url : imageUrls) {
            if (StringUtils.hasText(url)) {
                product.addImage(ProductImage.builder().imageUrl(url).sortOrder(order++).build());
            }
        }
    }

    private void validateSalePrice(Product product) {
        if (product.getSalePrice() != null && product.getSalePrice().compareTo(product.getPrice()) >= 0) {
            throw new BadRequestException("Giá khuyến mãi phải nhỏ hơn giá gốc");
        }
    }

    private String generateUniqueSlug(String name) {
        String base = SlugUtils.toSlug(name);
        String slug = base;
        int suffix = 2;
        while (productRepository.existsBySlug(slug)) {
            slug = base + "-" + suffix++;
        }
        return slug;
    }

    private Sort resolveSort(String sort) {
        if (sort == null) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        return switch (sort) {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "name_asc" -> Sort.by(Sort.Direction.ASC, "name");
            case "name_desc" -> Sort.by(Sort.Direction.DESC, "name");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
    }
}
