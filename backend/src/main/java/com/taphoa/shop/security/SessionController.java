package com.taphoa.shop.security;

import com.taphoa.shop.security.dto.AuthSessionResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

@RestController @RequestMapping("/api/sessions") @RequiredArgsConstructor @PreAuthorize("isAuthenticated()")
public class SessionController {
    private final AuthSessionService service;
    private final JwtService jwtService;
    @GetMapping public List<AuthSessionResponse> list(@AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) { return service.list(principal.getId(), current(request)); }
    @DeleteMapping("/{id}") public void revoke(@PathVariable String id, @AuthenticationPrincipal UserPrincipal principal) {
        service.revoke(id, principal.getId());
    }
    @DeleteMapping("/others") public void revokeOthers(@AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) { service.revokeOthers(principal.getId(), current(request)); }
    @PostMapping("/logout") public void logout(@AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest request) { service.revoke(current(request), principal.getId()); }
    private String current(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        return jwtService.extractSessionId(header.substring("Bearer ".length()));
    }
}
