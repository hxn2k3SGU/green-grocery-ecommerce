package com.taphoa.shop.employee;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.employee.dto.SalaryPaymentRequest;
import com.taphoa.shop.employee.dto.SalaryPaymentResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Bảng lương nhân viên — chỉ vai trò QUẢN LÝ. */
@RestController
@RequestMapping("/api/admin/salaries")
@RequiredArgsConstructor
@PreAuthorize("hasRole('MANAGER')")
public class AdminSalaryController {

    private final SalaryService salaryService;

    @GetMapping
    public PageResponse<SalaryPaymentResponse> findAll(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        return salaryService.findAll(year, month, page, size);
    }

    @GetMapping("/{id}")
    public SalaryPaymentResponse findById(@PathVariable Long id) {
        return salaryService.findById(id);
    }

    @PostMapping
    public ResponseEntity<SalaryPaymentResponse> create(@Valid @RequestBody SalaryPaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(salaryService.create(request));
    }

    /** Lập bảng lương hàng loạt cho toàn bộ nhân viên đang làm việc của một tháng. */
    @PostMapping("/generate")
    public ResponseEntity<List<SalaryPaymentResponse>> generate(
            @RequestParam int year,
            @RequestParam int month
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(salaryService.generateForPeriod(year, month));
    }

    @PutMapping("/{id}")
    public SalaryPaymentResponse update(@PathVariable Long id, @Valid @RequestBody SalaryPaymentRequest request) {
        return salaryService.update(id, request);
    }

    @PatchMapping("/{id}/pay")
    public SalaryPaymentResponse markPaid(@PathVariable Long id) {
        return salaryService.markPaid(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        salaryService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
