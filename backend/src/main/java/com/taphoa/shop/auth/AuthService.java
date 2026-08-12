package com.taphoa.shop.auth;

import com.taphoa.shop.auth.dto.AuthResponse;
import com.taphoa.shop.auth.dto.ForgotPasswordRequest;
import com.taphoa.shop.auth.dto.GoogleLoginRequest;
import com.taphoa.shop.auth.dto.LoginRequest;
import com.taphoa.shop.auth.dto.MessageResponse;
import com.taphoa.shop.auth.dto.RegisterRequest;
import com.taphoa.shop.auth.dto.UserResponse;
import com.taphoa.shop.common.TemporaryPasswordGenerator;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.ConflictException;
import com.taphoa.shop.common.exception.UnauthorizedException;
import com.taphoa.shop.mail.MailService;
import com.taphoa.shop.security.GoogleTokenVerifier;
import com.taphoa.shop.security.JwtService;
import com.taphoa.shop.security.AuthSessionService;
import com.taphoa.shop.user.AuthProvider;
import com.taphoa.shop.user.Role;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    /**
     * Thông báo duy nhất trả về cho /forgot-password, dù email có tồn tại hay không.
     * Mục đích: không để kẻ xấu dò xem email nào đã đăng ký trong hệ thống.
     */
    private static final String FORGOT_PASSWORD_MESSAGE =
            "Nếu email tồn tại trong hệ thống, chúng tôi đã gửi mật khẩu tạm tới hộp thư của bạn.";

    private static final String GOOGLE_EMAIL_TAKEN_MESSAGE =
            "Email này đã được đăng ký bằng mật khẩu. Vui lòng đăng nhập bằng email và mật khẩu.";

    /** avatar_url là VARCHAR(500) — cắt bớt để không vỡ ràng buộc cột. */
    private static final int MAX_AVATAR_URL_LENGTH = 500;
    private static final int MAX_FULL_NAME_LENGTH = 150;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final GoogleTokenVerifier googleTokenVerifier;
    private final PasswordResetProcessor passwordResetProcessor;
    private final AuthSessionService authSessionService;

    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("Email này đã được đăng ký");
        }

        User user = User.builder()
                .fullName(request.fullName())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .role(Role.CUSTOMER)
                .provider(AuthProvider.LOCAL)
                .mustChangePassword(false)
                .build();

        userRepository.save(user);

        return buildAuthResponse(user);
    }

    /**
     * Đăng nhập bằng mật khẩu. Chấp nhận HAI loại mật khẩu:
     *
     * <ol>
     *     <li>mật khẩu thật ({@code password_hash}) → đăng nhập bình thường;</li>
     *     <li>mật khẩu tạm còn hạn ({@code temp_password_hash}) → đăng nhập được, VÀ chỉ tới
     *         lúc này mới bật cờ buộc đổi mật khẩu.</li>
     * </ol>
     *
     * <p>Mọi trường hợp thất bại đều trả về cùng một thông báo 401. Nếu phân biệt
     * "email không tồn tại" / "tài khoản Google" / "sai mật khẩu" thì kẻ xấu chỉ cần đọc
     * thông báo là dò ra được danh sách email đã đăng ký của cửa hàng.
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());

        User user = userRepository.findByEmail(email)
                .orElseThrow(AuthService::invalidCredentials);

        // Tài khoản Google không có mật khẩu để so — trả về đúng thông báo chung.
        if (user.getProvider() == AuthProvider.GOOGLE || user.getPasswordHash() == null) {
            if (!matchesTempPassword(user, request.password())) {
                throw invalidCredentials();
            }
        }

        if (user.getPasswordHash() != null
                && passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            return buildAuthResponse(user);
        }

        if (!matchesTempPassword(user, request.password())) {
            throw invalidCredentials();
        }

        // Đăng nhập bằng mật khẩu tạm: từ đây mới khoá tài khoản cho tới khi đổi mật khẩu.
        user.setMustChangePassword(true);
        userRepository.save(user);

        return buildAuthResponse(user);
    }

    /** Mật khẩu tạm chỉ được chấp nhận khi còn hạn — hết hạn coi như không tồn tại. */
    private boolean matchesTempPassword(User user, String rawPassword) {
        return user.hasValidTempPassword()
                && passwordEncoder.matches(rawPassword, user.getTempPasswordHash());
    }

    private static UnauthorizedException invalidCredentials() {
        return new UnauthorizedException("Email hoặc mật khẩu không đúng");
    }

    /**
     * Chuẩn hoá email tại MỘT chỗ duy nhất. Thiếu bước này thì {@code Victim@Gmail.com} và
     * {@code victim@gmail.com} thành hai tài khoản khác nhau, và chốt chặn 409 cấm liên kết
     * tài khoản Google với tài khoản mật khẩu bị lách chỉ bằng cách đổi chữ hoa/thường.
     */
    private static String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Đăng nhập bằng Google ID token.
     *
     * <ul>
     *     <li>Email chưa tồn tại → tạo tài khoản mới provider=GOOGLE, không có mật khẩu.</li>
     *     <li>Email đã tồn tại với provider=GOOGLE → đăng nhập bình thường.</li>
     *     <li>Email đã tồn tại với provider=LOCAL → 409, KHÔNG tự động liên kết tài khoản.</li>
     * </ul>
     */
    @Transactional
    public AuthResponse loginWithGoogle(GoogleLoginRequest request) {
        GoogleTokenVerifier.GoogleUserInfo info = googleTokenVerifier.verify(request.idToken());

        // Chuẩn hoá trước khi tra cứu: nếu bỏ qua bước này, tài khoản đăng ký bằng
        // "Victim@Gmail.com" sẽ không khớp với "victim@gmail.com" do Google trả về,
        // và chốt chặn 409 bên dưới không bao giờ chạy.
        String email = normalizeEmail(info.email());

        Optional<User> existing = userRepository.findByEmail(email);
        User user;

        if (existing.isPresent()) {
            user = existing.get();
            if (user.getProvider() != AuthProvider.GOOGLE) {
                throw new ConflictException(GOOGLE_EMAIL_TAKEN_MESSAGE);
            }
            // Đồng bộ lại tên và ảnh đại diện mỗi lần đăng nhập.
            if (StringUtils.hasText(info.name())) {
                user.setFullName(truncate(info.name(), MAX_FULL_NAME_LENGTH));
            }
            if (StringUtils.hasText(info.picture())) {
                user.setAvatarUrl(truncate(info.picture(), MAX_AVATAR_URL_LENGTH));
            }
        } else {
            String fullName = StringUtils.hasText(info.name()) ? info.name() : email;
            user = User.builder()
                    .fullName(truncate(fullName, MAX_FULL_NAME_LENGTH))
                    .email(email)
                    .passwordHash(null)
                    .role(Role.CUSTOMER)
                    .provider(AuthProvider.GOOGLE)
                    .avatarUrl(truncate(info.picture(), MAX_AVATAR_URL_LENGTH))
                    .mustChangePassword(false)
                    .build();
        }

        userRepository.save(user);
        return buildAuthResponse(user);
    }

    /**
     * Quên mật khẩu. LUÔN trả về cùng một thông báo 200 để chống dò email đã đăng ký.
     *
     * <p>Toàn bộ phần việc nặng (tra CSDL, sinh mật khẩu, băm BCrypt, gửi mail) được đẩy sang
     * luồng nền và trả lời NGAY. Nếu làm đồng bộ thì nhánh "email có thật" tốn thêm ~100ms của
     * BCrypt so với nhánh "email không tồn tại", và kẻ xấu chỉ cần bấm giờ phản hồi là dò ra
     * email nào đã đăng ký — thông báo giống nhau cũng vô nghĩa.
     *
     * <p>Quan trọng: mật khẩu tạm ghi vào cột riêng, KHÔNG đụng {@code password_hash}. Nhờ vậy
     * kẻ xấu không thể khoá tài khoản người khác chỉ bằng cách gọi endpoint này.
     */
    public MessageResponse forgotPassword(ForgotPasswordRequest request) {
        String email = normalizeEmail(request.email());
        safeSend(() -> passwordResetProcessor.issueTemporaryPassword(email));
        return new MessageResponse(FORGOT_PASSWORD_MESSAGE);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(
                user.getId(), user.getEmail(), user.getRole().name(), user.getPasswordChangedAt());
        jakarta.servlet.http.HttpServletRequest request = null;
        var attributes = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
        if (attributes instanceof org.springframework.web.context.request.ServletRequestAttributes servlet) {
            request = servlet.getRequest();
        }
        authSessionService.create(jwtService.extractSessionId(token), user, jwtService.extractExpiration(token),
                request == null ? null : request.getRemoteAddr(), request == null ? null : request.getHeader("User-Agent"));
        return new AuthResponse(token, UserResponse.from(user));
    }

    /**
     * Lớp bảo vệ thứ hai: MailService đã @Async + try/catch, nhưng nếu hàng đợi từ chối
     * tác vụ thì lỗi vẫn có thể ném ngược về luồng request. Ở đây ta nuốt nốt.
     */
    private void safeSend(Runnable task) {
        try {
            task.run();
        } catch (Exception ex) {
            log.error("Không xếp lịch gửi được email: {}", ex.getMessage(), ex);
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }
}
