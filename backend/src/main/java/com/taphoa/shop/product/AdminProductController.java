package com.taphoa.shop.product;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.product.dto.AdminProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** Quản lý sản phẩm — chỉ vai trò QUẢN LÝ. */
@RestController
@RequestMapping("/api/admin/products")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANAGER')")
public class AdminProductController {

    private final ProductService productService;

    @GetMapping
    public PageResponse<AdminProductResponse> findAll(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return productService.findAllForAdmin(q, page, size);
    }

    @GetMapping("/{id}")
    public AdminProductResponse findById(@PathVariable Long id) {
        return productService.findByIdForAdmin(id);
    }
}
