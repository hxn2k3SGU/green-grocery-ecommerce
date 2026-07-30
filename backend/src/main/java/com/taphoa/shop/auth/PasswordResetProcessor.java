package com.taphoa.shop.auth;

import com.taphoa.shop.common.TemporaryPasswordGenerator;
import com.taphoa.shop.mail.MailService;
import com.taphoa.shop.user.AuthProvider;
import com.taphoa.shop.user.User;
import com.taphoa.shop.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * Xử lý nền cho chức năng "Quên mật khẩu".
 *
 * <p>Đặt ở bean RIÊNG chứ không nằm trong {@code AuthService} là có chủ đích: {@code @Async}
 * hoạt động thông qua proxy của Spring, nên nếu {@code AuthService} tự gọi phương thức
 * {@code @Async} của chính nó thì lời gọi KHÔNG đi qua proxy và sẽ chạy đồng bộ — mất tác dụng
 * chống dò email bằng cách đo thời gian phản hồi.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PasswordResetProcessor {

    /** Mật khẩu tạm chỉ sống 15 phút, giới hạn cửa sổ tấn công nếu hộp thư bị lộ về sau. */
    public static final int TEMP_PASSWORD_TTL_MINUTES = 15;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TemporaryPasswordGenerator temporaryPasswordGenerator;
    private final MailService mailService;

    /**
     * Cấp mật khẩu tạm rồi gửi email. Chạy hoàn toàn ở luồng nền nên mọi nhánh — email tồn tại,
     * không tồn tại, hay là tài khoản Google — đều mất đúng một khoảng thời gian như nhau
     * dưới góc nhìn của người gọi API.
     *
     * <p>Mật khẩu tạm ghi vào {@code temp_password_hash}, KHÔNG đụng tới {@code password_hash}:
     * mật khẩu thật của người dùng vẫn dùng được bình thường, nên kẻ xấu biết email cũng không
     * khoá được tài khoản của ai.
     */
    @Async("mailExecutor")
    @Transactional
    public void issueTemporaryPassword(String email) {
        try {
            Optional<User> found = userRepository.findByEmail(email);
            if (found.isEmpty()) {
                return;
            }
            User user = found.get();

            if (user.getProvider() == AuthProvider.GOOGLE) {
                // Tài khoản Google không có mật khẩu — chỉ nhắc, không đổi gì trong CSDL.
                mailService.sendGoogleAccountReminder(user.getEmail(), user.getFullName());
                return;
            }

            String temporaryPassword = temporaryPasswordGenerator.generate();
            user.setTempPasswordHash(passwordEncoder.encode(temporaryPassword));
            user.setTempPasswordExpiresAt(OffsetDateTime.now().plusMinutes(TEMP_PASSWORD_TTL_MINUTES));
            userRepository.save(user);

            mailService.sendTemporaryPassword(
                    user.getEmail(), user.getFullName(), temporaryPassword, TEMP_PASSWORD_TTL_MINUTES);
        } catch (Exception ex) {
            // Nuốt lỗi có chủ đích: đây là luồng nền, không có ai để trả lỗi về.
            log.error("Lỗi khi xử lý yêu cầu quên mật khẩu: {}", ex.getMessage(), ex);
        }
    }
}
