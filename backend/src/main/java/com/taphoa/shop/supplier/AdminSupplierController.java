package com.taphoa.shop.supplier;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.supplier.dto.SupplierRequest;
import com.taphoa.shop.supplier.dto.SupplierResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Quản lý nhà cung cấp — chỉ vai trò QUẢN LÝ.
 *
 * <p>{@code @PreAuthorize} ở đây là lớp phòng thủ thứ hai; luật chính đã nằm
 * trong {@code SecurityConfig}. Giữ cả hai để nếu ai đó sửa đường dẫn mà quên
 * cập nhật SecurityConfig thì quyền vẫn không bị hở.
 */
@RestController
@RequestMapping("/api/admin/suppliers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANAGER')")
public class AdminSupplierController {

    private final SupplierService supplierService;

    @GetMapping
    public PageResponse<SupplierResponse> findAll(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return supplierService.findAll(keyword, page, size);
    }

    /** Danh sách rút gọn cho ô chọn nhà cung cấp khi lập phiếu nhập. */
    @GetMapping("/active")
    public List<SupplierResponse> findActive() {
        return supplierService.findActive();
    }

    @GetMapping("/{id}")
    public SupplierResponse findById(@PathVariable Long id) {
        return supplierService.findById(id);
    }

    @PostMapping
    public ResponseEntity<SupplierResponse> create(@Valid @RequestBody SupplierRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(supplierService.create(request));
    }

    @PutMapping("/{id}")
    public SupplierResponse update(@PathVariable Long id, @Valid @RequestBody SupplierRequest request) {
        return supplierService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        supplierService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
