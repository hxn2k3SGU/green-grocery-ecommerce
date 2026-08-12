package com.taphoa.shop.inventory;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.inventory.dto.InventoryItemResponse;
import com.taphoa.shop.inventory.dto.InventorySummaryResponse;
import com.taphoa.shop.inventory.dto.InventoryMovementResponse;
import com.taphoa.shop.inventory.dto.InventoryAdjustmentRequest;
import com.taphoa.shop.inventory.dto.InventoryThresholdRequest;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Xem tồn kho — chức năng chung của CẢ HAI vai trò.
 *
 * <p>Khác biệt duy nhất: quản lý thấy thêm giá vốn và giá trị tồn kho, nhân viên
 * chỉ thấy số lượng. Việc cắt bớt dữ liệu làm ở TẦNG SERVER, không phải chỉ ẩn
 * trên giao diện — ẩn ở giao diện thì mở tab Network là đọc được.
 */
@RestController
@RequestMapping("/api/admin/inventory")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('STAFF', 'MANAGER')")
public class AdminInventoryController {

    private final InventoryService inventoryService;

    @GetMapping
    public PageResponse<InventoryItemResponse> findAll(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "false") boolean lowStockOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return inventoryService.findAll(keyword, lowStockOnly, isManager(principal), page, size);
    }

    @GetMapping("/summary")
    public InventorySummaryResponse summary(@AuthenticationPrincipal UserPrincipal principal) {
        return inventoryService.summary(isManager(principal));
    }

    @GetMapping("/movements")
    public PageResponse<InventoryMovementResponse> movements(
            @RequestParam(required = false) Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return inventoryService.movements(productId, page, size);
    }

    @PostMapping("/{productId}/adjustments")
    @PreAuthorize("hasRole('MANAGER')")
    public InventoryItemResponse adjust(
            @PathVariable Long productId,
            @Valid @RequestBody InventoryAdjustmentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        return inventoryService.adjust(productId, request.newQuantity(), request.reason(), principal.getId());
    }

    @PatchMapping("/{productId}/threshold")
    @PreAuthorize("hasRole('MANAGER')")
    public InventoryItemResponse updateThreshold(
            @PathVariable Long productId,
            @Valid @RequestBody InventoryThresholdRequest request) {
        return inventoryService.updateThreshold(productId, request.minStockQuantity());
    }

    private static boolean isManager(UserPrincipal principal) {
        return principal.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_MANAGER".equals(authority.getAuthority()));
    }
}
