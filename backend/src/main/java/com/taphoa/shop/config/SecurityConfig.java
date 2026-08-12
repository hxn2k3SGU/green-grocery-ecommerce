package com.taphoa.shop.config;

import com.taphoa.shop.security.JwtAuthFilter;
import com.taphoa.shop.security.MustChangePasswordFilter;
import com.taphoa.shop.security.RateLimitFilter;
import com.taphoa.shop.audit.AdminAuditFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
// Bật @PreAuthorize trên các controller của khu quản trị — lớp phòng thủ thứ hai
// bên cạnh bảng phân quyền theo đường dẫn bên dưới.
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;
    private final MustChangePasswordFilter mustChangePasswordFilter;
    private final UserDetailsService userDetailsService;
    private final RateLimitFilter rateLimitFilter;
    private final AdminAuditFilter adminAuditFilter;

    @Value("${app.cors.allowed-origins}")
    private String allowedOrigins;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(passwordEncoder());
        provider.setUserDetailsService(userDetailsService);
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/chat/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/products/**", "/api/categories/**").permitAll()
                        .requestMatchers("/uploads/**").permitAll()
                        .requestMatchers("/api/payments/vnpay/return", "/api/payments/vnpay/ipn").permitAll()
                        .requestMatchers("/actuator/health").permitAll()

                        // Luồng mua hàng online chỉ dành cho tài khoản khách. Tài khoản nội bộ
                        // phải dùng POS hoặc khu quản trị, không được tạo đơn dưới tên khách.
                        .requestMatchers("/api/orders", "/api/orders/**").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.POST, "/api/payments/vnpay/create-url").hasRole("CUSTOMER")

                        // ---------------------------------------------------------------
                        // BẢNG PHÂN QUYỀN KHU QUẢN TRỊ
                        // ---------------------------------------------------------------
                        // Thứ tự các dòng dưới đây CÓ Ý NGHĨA: Spring lấy dòng khớp đầu tiên.
                        // Luật riêng phải đứng trước luật chung "/api/admin/**", nếu đảo lại
                        // thì nhân viên mất sạch quyền vì bị dòng chung nuốt trước.

                        // Xem tồn kho — vai trò nào trong cửa hàng cũng cần.
                        .requestMatchers("/api/admin/inventory/**").hasAnyRole("STAFF", "MANAGER")

                        // Bán hàng tại quầy chỉ dành cho nhân viên; quản lý và nhân viên đều cần
                        // theo dõi, cập nhật trạng thái đơn khách đặt trên website.
                        .requestMatchers("/api/admin/pos/**").hasRole("STAFF")
                        .requestMatchers("/api/admin/orders/**").hasAnyRole("STAFF", "MANAGER")
                        .requestMatchers("/api/admin/returns/**").hasAnyRole("STAFF", "MANAGER")

                        // Còn lại của khu quản trị (nhân viên, lương, thống kê, nhà cung cấp,
                        // phiếu nhập, sản phẩm, danh mục, khuyến mãi) — việc của quản lý.
                        .requestMatchers("/api/admin/**").hasRole("MANAGER")

                        // Sửa sản phẩm/danh mục qua endpoint công khai cũng chỉ quản lý mới được.
                        .requestMatchers(HttpMethod.POST, "/api/products/**", "/api/categories/**").hasRole("MANAGER")
                        .requestMatchers(HttpMethod.PUT, "/api/products/*/reviews/me").hasRole("CUSTOMER")
                        .requestMatchers(HttpMethod.PUT, "/api/products/**", "/api/categories/**").hasRole("MANAGER")
                        .requestMatchers(HttpMethod.DELETE, "/api/products/**", "/api/categories/**").hasRole("MANAGER")

                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(adminAuditFilter, JwtAuthFilter.class)
                // Chạy ngay sau JwtAuthFilter (đã có Authentication) và trước tầng phân quyền,
                // để chặn tài khoản đang bị buộc đổi mật khẩu ở TẦNG SERVER.
                .addFilterAfter(mustChangePasswordFilter, JwtAuthFilter.class);

        return http.build();
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> disableRateLimitAutoRegistration(RateLimitFilter filter) {
        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public FilterRegistrationBean<AdminAuditFilter> disableAuditAutoRegistration(AdminAuditFilter filter) {
        FilterRegistrationBean<AdminAuditFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    /**
     * Spring Boot tự đăng ký mọi bean kiểu Filter vào servlet container. Ta tắt việc đó
     * cho MustChangePasswordFilter: nó chỉ được phép chạy bên trong chuỗi filter của
     * Spring Security (nơi SecurityContext đã có Authentication).
     */
    @Bean
    public FilterRegistrationBean<MustChangePasswordFilter> disableMustChangePasswordAutoRegistration(
            MustChangePasswordFilter filter
    ) {
        FilterRegistrationBean<MustChangePasswordFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(allowedOrigins.split(",")));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
