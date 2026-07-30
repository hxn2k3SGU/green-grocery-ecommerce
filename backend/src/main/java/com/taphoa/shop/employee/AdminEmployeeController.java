package com.taphoa.shop.employee;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.employee.dto.EmployeeRequest;
import com.taphoa.shop.employee.dto.EmployeeResponse;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Quản lý danh sách nhân viên — chỉ vai trò QUẢN LÝ. */
@RestController
@RequestMapping("/api/admin/employees")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANAGER')")
public class AdminEmployeeController {

    private final EmployeeService employeeService;

    @GetMapping
    public PageResponse<EmployeeResponse> findAll(
            @RequestParam(required = false) EmployeeStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return employeeService.findAll(status, page, size);
    }

    /** Danh sách rút gọn cho ô chọn nhân viên khi lập bảng lương. */
    @GetMapping("/active")
    public List<EmployeeResponse> findActive() {
        return employeeService.findActive();
    }

    @GetMapping("/{id}")
    public EmployeeResponse findById(@PathVariable Long id) {
        return employeeService.findById(id);
    }

    @PostMapping
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(employeeService.create(request));
    }

    @PutMapping("/{id}")
    public EmployeeResponse update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody EmployeeRequest request
    ) {
        // Truyền id người đang đăng nhập xuống để service chặn tự hạ quyền chính mình.
        return employeeService.update(id, request, principal.getId());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        employeeService.delete(id, principal.getId());
        return ResponseEntity.noContent().build();
    }
}
