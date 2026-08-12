package com.taphoa.shop.notification;

import com.taphoa.shop.common.PageResponse;
import com.taphoa.shop.notification.dto.NotificationResponse;
import com.taphoa.shop.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/notifications") @RequiredArgsConstructor @PreAuthorize("isAuthenticated()")
public class NotificationController {
    private final NotificationService service;
    @GetMapping public PageResponse<NotificationResponse> list(@AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return service.list(principal.getId(), page, size);
    }
    @GetMapping("/unread-count") public Map<String, Long> unread(@AuthenticationPrincipal UserPrincipal principal) {
        return Map.of("count", service.unread(principal.getId()));
    }
    @PatchMapping("/{id}/read") public NotificationResponse read(@PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) { return service.read(id, principal.getId()); }
}
