package com.taphoa.shop.inventory;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.inventory.dto.*;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/admin/stocktakes") @RequiredArgsConstructor @PreAuthorize("hasRole('MANAGER')")
public class AdminStocktakeController {
    private final StocktakeService service;
    @GetMapping public PageResponse<StocktakeResponse> list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) { return service.list(page, size); }
    @GetMapping("/{id}") public StocktakeResponse get(@PathVariable Long id) { return service.get(id); }
    @PostMapping public StocktakeResponse create(@Valid @RequestBody StocktakeRequest request,
            @AuthenticationPrincipal UserPrincipal principal) { return service.create(request, principal.getId()); }
    @PostMapping("/{id}/complete") public StocktakeResponse complete(@PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) { return service.complete(id, principal.getId()); }
    @PostMapping("/{id}/cancel") public StocktakeResponse cancel(@PathVariable Long id) { return service.cancel(id); }
}
