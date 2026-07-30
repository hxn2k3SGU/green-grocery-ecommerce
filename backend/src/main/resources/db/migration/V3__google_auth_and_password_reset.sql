-- V3: Hỗ trợ đăng nhập bằng Google và luồng "Quên mật khẩu" (mật khẩu tạm).
-- KHÔNG sửa V1/V2 vì hai file đó đã chạy trên DB thật (Flyway kiểm tra checksum).

-- Cờ bắt buộc đổi mật khẩu: bật lên khi hệ thống cấp mật khẩu tạm qua email.
ALTER TABLE users
    ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT false;

-- Nguồn tài khoản: đăng ký bằng mật khẩu (LOCAL) hay đăng nhập bằng Google (GOOGLE).
ALTER TABLE users
    ADD COLUMN provider VARCHAR(20) NOT NULL DEFAULT 'LOCAL';

ALTER TABLE users
    ADD CONSTRAINT chk_users_provider CHECK (provider IN ('LOCAL', 'GOOGLE'));

-- Ảnh đại diện lấy từ Google ID token (tài khoản LOCAL để trống).
ALTER TABLE users
    ADD COLUMN avatar_url VARCHAR(500);

-- Tài khoản Google không có mật khẩu nên password_hash phải cho phép NULL.
ALTER TABLE users
    ALTER COLUMN password_hash DROP NOT NULL;

-- Nhưng tài khoản LOCAL thì bắt buộc phải có mật khẩu.
ALTER TABLE users
    ADD CONSTRAINT chk_users_local_has_password
        CHECK (provider <> 'LOCAL' OR password_hash IS NOT NULL);
