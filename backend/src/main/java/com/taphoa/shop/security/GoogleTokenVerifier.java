package com.taphoa.shop.security;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.taphoa.shop.common.exception.BadRequestException;
import com.taphoa.shop.common.exception.UnauthorizedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Collections;

/**
 * Kiểm tra Google ID token do trình duyệt gửi lên.
 *
 * <p>{@link GoogleIdTokenVerifier} tự động kiểm tra chữ ký (tải khoá công khai của Google),
 * issuer và hạn sử dụng. Ta bổ sung {@code setAudience(clientId)} để chắc chắn token được
 * phát hành cho đúng ứng dụng này, và kiểm tra {@code email_verified}.
 */
@Component
@Slf4j
public class GoogleTokenVerifier {

    private final String clientId;
    private final GoogleIdTokenVerifier verifier;

    public GoogleTokenVerifier(@Value("${app.google.client-id:}") String clientId) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.verifier = StringUtils.hasText(this.clientId)
                ? new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                        .setAudience(Collections.singletonList(this.clientId))
                        .build()
                : null;

        if (this.verifier == null) {
            log.warn("Chưa cấu hình TAPHOA_GOOGLE_CLIENT_ID — chức năng đăng nhập bằng Google đang tắt.");
        }
    }

    /**
     * @throws BadRequestException  khi server chưa được cấu hình Google Client ID
     * @throws UnauthorizedException khi token sai chữ ký / sai audience / hết hạn / email chưa xác minh
     */
    public GoogleUserInfo verify(String idTokenString) {
        if (verifier == null) {
            throw new BadRequestException(
                    "Máy chủ chưa cấu hình đăng nhập bằng Google. Vui lòng đặt biến môi trường TAPHOA_GOOGLE_CLIENT_ID.");
        }

        GoogleIdToken idToken;
        try {
            idToken = verifier.verify(idTokenString);
        } catch (Exception ex) {
            log.warn("Không xác minh được Google ID token: {}", ex.getMessage());
            throw new UnauthorizedException("Không xác minh được thông tin đăng nhập Google. Vui lòng thử lại.");
        }

        if (idToken == null) {
            throw new UnauthorizedException("Thông tin đăng nhập Google không hợp lệ hoặc đã hết hạn.");
        }

        GoogleIdToken.Payload payload = idToken.getPayload();

        if (!Boolean.TRUE.equals(payload.getEmailVerified())) {
            throw new UnauthorizedException("Email Google của bạn chưa được xác minh nên không thể đăng nhập.");
        }

        String email = payload.getEmail();
        if (!StringUtils.hasText(email)) {
            throw new UnauthorizedException("Không lấy được email từ tài khoản Google.");
        }

        return new GoogleUserInfo(
                // Chuẩn hoá ngay tại nguồn: email so khớp phải nhất quán chữ thường, nếu không
                // chốt chặn "email này đã đăng ký bằng mật khẩu" sẽ bị lách bằng chữ hoa/thường.
                email.trim().toLowerCase(java.util.Locale.ROOT),
                asText(payload.get("name")),
                asText(payload.get("picture"))
        );
    }

    private String asText(Object value) {
        return value == null ? null : value.toString();
    }

    /** Thông tin rút ra từ Google ID token sau khi đã xác minh. */
    public record GoogleUserInfo(String email, String name, String picture) {
    }
}
