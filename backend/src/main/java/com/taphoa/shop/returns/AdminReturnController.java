package com.taphoa.shop.returns;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.returns.dto.*;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin/returns") @RequiredArgsConstructor
@PreAuthorize("hasAnyRole('STAFF','MANAGER')")
public class AdminReturnController {
    private final ReturnService returnService;
    @GetMapping public PageResponse<ReturnResponse> findAll(@RequestParam(required = false) ReturnStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return returnService.findAll(status, page, size);
    }
    @PatchMapping("/{id}") public ReturnResponse review(@PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody ReviewReturnRequest request) {
        return returnService.review(id, request.status(), request.note(), principal.getId());
    }
}
