package com.taphoa.shop.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final int generalLimit;
    private final int authLimit;
    public RateLimitFilter(@Value("${app.rate-limit.requests-per-minute:300}") int generalLimit,
            @Value("${app.rate-limit.auth-requests-per-minute:10}") int authLimit) {
        this.generalLimit = generalLimit; this.authLimit = authLimit;
    }
    @Override protected void doFilterInternal(@NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response, @NonNull FilterChain chain) throws ServletException, IOException {
        if ("OPTIONS".equals(request.getMethod())) { chain.doFilter(request, response); return; }
        boolean auth = request.getRequestURI().matches("/api/auth/(login|google|forgot-password)");
        int limit = auth ? authLimit : generalLimit;
        long minute = Instant.now().getEpochSecond() / 60;
        String key = request.getRemoteAddr() + ":" + (auth ? "auth" : "api");
        Window window = windows.compute(key, (ignored, existing) ->
                existing == null || existing.minute != minute ? new Window(minute) : existing);
        int count = window.count.incrementAndGet();
        response.setHeader("X-RateLimit-Limit", String.valueOf(limit));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, limit - count)));
        if (count > limit) {
            response.setStatus(429); response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8"); response.getWriter().write("{\"message\":\"Bạn thao tác quá nhanh, vui lòng thử lại sau ít phút\"}");
            return;
        }
        if (windows.size() > 10_000) windows.entrySet().removeIf(entry -> entry.getValue().minute < minute - 2);
        chain.doFilter(request, response);
    }
    private static final class Window { final long minute; final AtomicInteger count = new AtomicInteger(); Window(long minute) { this.minute = minute; } }
}
