package com.taphoa.shop.review;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.review.dto.*;
import com.taphoa.shop.security.UserPrincipal;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController @RequiredArgsConstructor
public class ReviewController {
    private final ReviewService service;
    @GetMapping("/api/products/{productId}/reviews")
    public PageResponse<ReviewResponse> list(@PathVariable Long productId, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) { return service.publicReviews(productId, page, size); }
    @PutMapping("/api/products/{productId}/reviews/me") @PreAuthorize("hasRole('CUSTOMER')")
    public ReviewResponse save(@PathVariable Long productId, @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ReviewRequest request) { return service.save(productId, principal.getId(), request); }
    @GetMapping("/api/admin/reviews") @PreAuthorize("hasRole('MANAGER')")
    public PageResponse<ReviewResponse> admin(@RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) { return service.admin(page, size); }
    @PatchMapping("/api/admin/reviews/{id}/visibility") @PreAuthorize("hasRole('MANAGER')")
    public ReviewResponse visibility(@PathVariable Long id, @Valid @RequestBody ReviewVisibilityRequest request) {
        return service.visibility(id, request.visible());
    }
}
