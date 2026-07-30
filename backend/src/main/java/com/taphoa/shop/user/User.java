package com.taphoa.shop.user;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    /**
     * Có thể null: tài khoản đăng nhập bằng Google không đặt mật khẩu.
     * Ràng buộc "LOCAL thì bắt buộc có mật khẩu" nằm ở CHECK constraint trong migration V3.
     */
    @Column(name = "password_hash")
    private String passwordHash;

    @Column(length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Role role = Role.CUSTOMER;

    /**
     * Bật khi người dùng vừa ĐĂNG NHẬP BẰNG mật khẩu tạm. Khi cờ này còn bật,
     * người dùng bị chặn ở tầng server, chỉ được gọi các API đổi mật khẩu.
     *
     * <p>Lưu ý: cờ này KHÔNG bật ở bước gửi mật khẩu tạm — nếu bật sớm thì bất kỳ ai
     * biết email cũng khoá được tài khoản người khác chỉ bằng một request.
     */
    @Column(name = "must_change_password", nullable = false)
    @Builder.Default
    private Boolean mustChangePassword = false;

    /**
     * Mật khẩu tạm (BCrypt) do chức năng "Quên mật khẩu" cấp, lưu ở cột RIÊNG.
     *
     * <p>Đây là điểm mấu chốt về bảo mật: {@code password_hash} không bị đụng tới, nên
     * yêu cầu đặt lại mật khẩu của kẻ xấu KHÔNG làm mất mật khẩu thật của nạn nhân.
     * Người dùng đăng nhập được bằng cả hai cho tới khi đổi mật khẩu.
     */
    @Column(name = "temp_password_hash")
    private String tempPasswordHash;

    /** Hạn dùng của mật khẩu tạm (15 phút kể từ lúc cấp). */
    @Column(name = "temp_password_expires_at")
    private OffsetDateTime tempPasswordExpiresAt;

    /**
     * Mốc đổi mật khẩu gần nhất. Được nhúng vào JWT làm claim {@code pwdAt};
     * token phát trước mốc này bị từ chối, nhờ đó đổi mật khẩu cắt được mọi phiên cũ.
     */
    @Column(name = "password_changed_at", nullable = false)
    @Builder.Default
    private OffsetDateTime passwordChangedAt = OffsetDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private AuthProvider provider = AuthProvider.LOCAL;

    /** Ảnh đại diện lấy từ Google ID token (null với tài khoản LOCAL). */
    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
        if (mustChangePassword == null) {
            mustChangePassword = false;
        }
        if (provider == null) {
            provider = AuthProvider.LOCAL;
        }
        if (passwordChangedAt == null) {
            passwordChangedAt = OffsetDateTime.now();
        }
    }

    /** Tiện ích tránh NullPointerException khi đọc cờ từ dữ liệu cũ. */
    public boolean isMustChangePassword() {
        return Boolean.TRUE.equals(mustChangePassword);
    }

    /** Mật khẩu tạm chỉ hợp lệ khi có hash VÀ chưa quá hạn. */
    public boolean hasValidTempPassword() {
        return tempPasswordHash != null
                && tempPasswordExpiresAt != null
                && tempPasswordExpiresAt.isAfter(OffsetDateTime.now());
    }

    /** Xoá mật khẩu tạm sau khi đã dùng xong hoặc khi đặt mật khẩu mới. */
    public void clearTempPassword() {
        this.tempPasswordHash = null;
        this.tempPasswordExpiresAt = null;
    }
}
