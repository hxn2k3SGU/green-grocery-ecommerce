package com.taphoa.shop.audit;

import com.taphoa.shop.audit.dto.AdminAuditResponse;
import com.taphoa.shop.common.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin/audit-logs") @RequiredArgsConstructor @PreAuthorize("hasRole('MANAGER')")
public class AdminAuditController {
    private final AdminAuditService service;
    @GetMapping public PageResponse<AdminAuditResponse> findAll(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) { return service.findAll(page, size); }
}
