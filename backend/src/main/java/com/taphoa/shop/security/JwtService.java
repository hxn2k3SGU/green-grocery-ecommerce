package com.taphoa.shop.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Date;
import java.util.UUID;

@Service
@Slf4j
public class JwtService {

    /** Tên claim mang mốc đổi mật khẩu, dùng để vô hiệu hoá token phát trước đó. */
    public static final String CLAIM_PASSWORD_CHANGED_AT = "pwdAt";

    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret:}") String secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs
    ) {
        this.key = resolveKey(secret);
        this.expirationMs = expirationMs;
    }

    /**
     * Không bao giờ dùng hằng số bí mật nằm sẵn trong mã nguồn: bất kỳ ai đọc được repo
     * cũng tự ký được token giả mạo quản trị viên. Khi biến môi trường trống, ta sinh khoá
     * ngẫu nhiên trong bộ nhớ — an toàn, đổi lại token mất hiệu lực sau mỗi lần khởi động.
     */
    private SecretKey resolveKey(String secret) {
        byte[] bytes = StringUtils.hasText(secret)
                ? secret.trim().getBytes(StandardCharsets.UTF_8)
                : new byte[0];

        if (bytes.length >= MIN_SECRET_BYTES) {
            return Keys.hmacShaKeyFor(bytes);
        }

        if (bytes.length > 0) {
            log.warn("TAPHOA_JWT_SECRET quá ngắn ({} byte, cần tối thiểu {}). Bỏ qua, dùng khoá ngẫu nhiên.",
                    bytes.length, MIN_SECRET_BYTES);
        }

        byte[] random = new byte[64];
        new SecureRandom().nextBytes(random);
        log.warn("""

                ================================================================
                 CHƯA ĐẶT TAPHOA_JWT_SECRET — đang dùng khoá ký ngẫu nhiên tạm.
                 Hệ quả: mọi phiên đăng nhập sẽ mất hiệu lực sau khi khởi động lại
                 backend. Hãy đặt biến môi trường TAPHOA_JWT_SECRET (chuỗi ngẫu
                 nhiên từ 32 ký tự trở lên) trước khi dùng thật.
                ================================================================""");
        return Keys.hmacShaKeyFor(random);
    }

    public String generateToken(Long userId, String email, String role, OffsetDateTime passwordChangedAt) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(email)
                .claim("userId", userId)
                .claim("role", role)
                .claim(CLAIM_PASSWORD_CHANGED_AT, toEpochMillis(passwordChangedAt))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(key)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(String token) {
        return parseClaims(token).getSubject();
    }

    public String extractSessionId(String token) { return parseClaims(token).getId(); }

    public OffsetDateTime extractExpiration(String token) {
        return parseClaims(token).getExpiration().toInstant().atOffset(java.time.ZoneOffset.UTC);
    }

    public boolean isValid(String token) {
        try {
            Claims claims = parseClaims(token);
            return claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Token còn hiệu lực chỉ khi mốc đổi mật khẩu trong token khớp với mốc hiện tại trong CSDL.
     * Nhờ vậy đổi mật khẩu sẽ cắt đứt mọi phiên đăng nhập cũ, kể cả token đã bị đánh cắp.
     *
     * <p>Token phát trước khi tính năng này tồn tại sẽ thiếu claim — coi như không hợp lệ,
     * người dùng chỉ cần đăng nhập lại.
     */
    public boolean matchesPasswordVersion(Claims claims, OffsetDateTime passwordChangedAt) {
        Object raw = claims.get(CLAIM_PASSWORD_CHANGED_AT);
        if (!(raw instanceof Number number)) {
            return false;
        }
        return number.longValue() == toEpochMillis(passwordChangedAt);
    }

    private long toEpochMillis(OffsetDateTime time) {
        return time == null ? 0L : time.toInstant().toEpochMilli();
    }
}
