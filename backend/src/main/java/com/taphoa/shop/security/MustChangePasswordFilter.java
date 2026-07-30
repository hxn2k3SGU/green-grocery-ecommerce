package com.taphoa.shop.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taphoa.shop.common.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Chặn ở TẦNG SERVER người dùng đang mang cờ {@code must_change_password = true}.
 *
 * <p>Chạy ngay sau {@link JwtAuthFilter} (đã đặt Authentication vào SecurityContext)
 * và trước tầng phân quyền, nên không có cách nào lách bằng cách gọi API trực tiếp.
 * Chặn ở giao diện là chưa đủ.
 *
 * <p>Danh sách được phép đi qua:
 * <ul>
 *     <li>{@code PUT  /api/users/me/password} — chính là hành động cần làm</li>
 *     <li>{@code GET  /api/users/me} — để giao diện biết trạng thái tài khoản</li>
 *     <li>mọi endpoint dưới {@code /api/auth/**}</li>
 *     <li>mọi endpoint GET công khai: products, categories, uploads</li>
 *     <li>preflight {@code OPTIONS} của CORS</li>
 * </ul>
 * Mọi request khác trả về 403 kèm JSON {@link ApiError} (không phải trang lỗi HTML).
 */
@Component
@RequiredArgsConstructor
public class MustChangePasswordFilter extends OncePerRequestFilter {

    static final String MESSAGE = "Vui lòng đổi mật khẩu trước khi tiếp tục sử dụng.";

    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        if (!isLockedUser() || isAllowed(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        writeForbidden(response);
    }

    private boolean isLockedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !(authentication.getPrincipal() instanceof UserPrincipal principal)
                || !principal.isMustChangePassword()) {
            return false;
        }
        // Tài khoản Google không có mật khẩu để đổi. Nếu vẫn khoá thì họ mắc kẹt vĩnh viễn:
        // lối thoát duy nhất (đổi mật khẩu) luôn trả lỗi. Ràng buộc CHECK trong V4 cũng chặn
        // trạng thái này ở tầng CSDL, đây là lớp bảo vệ thứ hai.
        return principal.getProvider() != com.taphoa.shop.user.AuthProvider.GOOGLE;
    }

    private boolean isAllowed(HttpServletRequest request) {
        String path = request.getRequestURI();
        String method = request.getMethod();

        if (HttpMethod.OPTIONS.matches(method)) {
            return true;
        }
        if (path.startsWith("/api/auth/")) {
            return true;
        }
        if (HttpMethod.GET.matches(method) && "/api/users/me".equals(path)) {
            return true;
        }
        if (HttpMethod.PUT.matches(method) && "/api/users/me/password".equals(path)) {
            return true;
        }
        // Vẫn cho xem hàng hoá công khai để trang chủ không vỡ.
        return HttpMethod.GET.matches(method)
                && (path.startsWith("/api/products")
                || path.startsWith("/api/categories")
                || path.startsWith("/uploads/"));
    }

    private void writeForbidden(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        objectMapper.writeValue(
                response.getWriter(),
                ApiError.of(HttpStatus.FORBIDDEN.value(), MESSAGE)
        );
    }
}
