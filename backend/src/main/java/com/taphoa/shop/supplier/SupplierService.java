package com.taphoa.shop.supplier;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ConflictException;
import com.taphoa.shop.common.exception.ResourceNotFoundException;
import com.taphoa.shop.purchase.PurchaseOrderRepository;
import com.taphoa.shop.supplier.dto.SupplierRequest;
import com.taphoa.shop.supplier.dto.SupplierResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    @Transactional(readOnly = true)
    public PageResponse<SupplierResponse> findAll(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Supplier> result = StringUtils.hasText(keyword)
                ? supplierRepository.findByNameContainingIgnoreCaseOrderByNameAsc(keyword.trim(), pageable)
                : supplierRepository.findAllByOrderByNameAsc(pageable);
        return PageResponse.of(result.map(SupplierResponse::from));
    }

    /** Danh sách nhà cung cấp đang hợp tác — dùng cho ô chọn khi lập phiếu nhập. */
    @Transactional(readOnly = true)
    public List<SupplierResponse> findActive() {
        return supplierRepository.findByIsActiveTrueOrderByNameAsc()
                .stream()
                .map(SupplierResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public SupplierResponse findById(Long id) {
        return SupplierResponse.from(getOrThrow(id));
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        String name = request.name().trim();
        if (supplierRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Đã có nhà cung cấp tên \"" + name + "\"");
        }

        Supplier supplier = Supplier.builder()
                .name(name)
                .contactPerson(trimToNull(request.contactPerson()))
                .phone(trimToNull(request.phone()))
                .email(trimToNull(request.email()))
                .address(trimToNull(request.address()))
                .taxCode(trimToNull(request.taxCode()))
                .note(trimToNull(request.note()))
                .isActive(request.isActive() == null || request.isActive())
                .build();

        return SupplierResponse.from(supplierRepository.save(supplier));
    }

    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = getOrThrow(id);
        String name = request.name().trim();

        // Chỉ báo trùng khi thực sự đổi sang tên của một nhà cung cấp khác.
        if (!supplier.getName().equalsIgnoreCase(name) && supplierRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Đã có nhà cung cấp tên \"" + name + "\"");
        }

        supplier.setName(name);
        supplier.setContactPerson(trimToNull(request.contactPerson()));
        supplier.setPhone(trimToNull(request.phone()));
        supplier.setEmail(trimToNull(request.email()));
        supplier.setAddress(trimToNull(request.address()));
        supplier.setTaxCode(trimToNull(request.taxCode()));
        supplier.setNote(trimToNull(request.note()));
        if (request.isActive() != null) {
            supplier.setIsActive(request.isActive());
        }

        return SupplierResponse.from(supplierRepository.save(supplier));
    }

    @Transactional
    public void delete(Long id) {
        Supplier supplier = getOrThrow(id);

        // Xoá nhà cung cấp đã có phiếu nhập sẽ làm hỏng lịch sử nhập hàng
        // (khoá ngoại ON DELETE RESTRICT cũng chặn, nhưng bắt sớm ở đây để
        // trả về thông báo tiếng Việt thay vì lỗi 500 từ tầng cơ sở dữ liệu).
        long purchaseCount = purchaseOrderRepository.countBySupplierId(id);
        if (purchaseCount > 0) {
            throw new BadRequestException(
                    "Nhà cung cấp này đã có " + purchaseCount + " phiếu nhập nên không xoá được. "
                            + "Hãy chuyển sang trạng thái Ngừng hợp tác."
            );
        }

        supplierRepository.delete(supplier);
    }

    public Supplier getOrThrow(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhà cung cấp"));
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
