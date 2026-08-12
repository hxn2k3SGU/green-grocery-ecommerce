package com.taphoa.shop.audit;

import com.taphoa.shop.security.UserPrincipal;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component @RequiredArgsConstructor
public class AdminAuditFilter extends OncePerRequestFilter {
    private final AdminAuditService service;
    @Override protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/admin/")
                || "GET".equals(request.getMethod()) || "OPTIONS".equals(request.getMethod());
    }
    @Override protected void doFilterInternal(@NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response, @NonNull FilterChain chain) throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        Long id = null; String email = null;
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) { id = principal.getId(); email = principal.getEmail(); }
        try { chain.doFilter(request, response); }
        finally {
            try { service.record(id, email, request.getMethod(), request.getRequestURI(), response.getStatus(), request.getRemoteAddr()); }
            catch (RuntimeException ignored) { /* audit failure must not alter the business response */ }
        }
    }
}
