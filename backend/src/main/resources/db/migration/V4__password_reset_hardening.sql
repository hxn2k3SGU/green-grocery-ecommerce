-- V4: Gia cố luồng "Quên mật khẩu" và chuẩn hoá email.
-- KHÔNG sửa V1/V2/V3 (Flyway kiểm tra checksum) — mọi thay đổi schema nằm ở file MỚI này.
--
-- Nội dung:
--   1. Mật khẩu tạm lưu ở CỘT RIÊNG, có hạn dùng → yêu cầu quên mật khẩu không còn
--      phá được mật khẩu thật của nạn nhân.
--   2. password_changed_at → dùng làm mốc vô hiệu hoá token JWT phát trước khi đổi mật khẩu.
--   3. Chuẩn hoá email về chữ thường + unique index theo lower(email) → chốt chặn 409
--      giữa tài khoản LOCAL và GOOGLE không lách được bằng cách đổi hoa/thường.
--   4. Tài khoản GOOGLE không bao giờ được mang cờ must_change_password (sẽ kẹt vĩnh viễn).

-- ---------------------------------------------------------------------------
-- 1. Mật khẩu tạm ở cột riêng, KHÔNG đụng vào password_hash
-- ---------------------------------------------------------------------------
ALTER TABLE users
    ADD COLUMN temp_password_hash VARCHAR(255);

ALTER TABLE users
    ADD COLUMN temp_password_expires_at TIMESTAMPTZ;

-- Hai cột luôn đi cùng nhau: có hash thì phải có hạn, và ngược lại.
ALTER TABLE users
    ADD CONSTRAINT chk_users_temp_password_pair
        CHECK ((temp_password_hash IS NULL) = (temp_password_expires_at IS NULL));

-- ---------------------------------------------------------------------------
-- 2. Mốc thời gian đổi mật khẩu gần nhất (vô hiệu hoá token cũ)
-- ---------------------------------------------------------------------------
ALTER TABLE users
    ADD COLUMN password_changed_at TIMESTAMPTZ NOT NULL DEFAULT now();

-- Tài khoản đang có: lấy luôn thời điểm tạo cho đúng sự thật.
UPDATE users
SET password_changed_at = created_at
WHERE created_at IS NOT NULL;

-- ---------------------------------------------------------------------------
-- 3. Chuẩn hoá email về chữ thường
-- ---------------------------------------------------------------------------
-- AN TOÀN DỮ LIỆU: nếu đang tồn tại hai dòng chỉ khác hoa/thường thì UPDATE bên dưới
-- sẽ vi phạm ràng buộc unique. Ta dừng migration lại kèm thông báo rõ ràng thay vì
-- xoá / đổi tên tài khoản của người dùng.
DO
$$
    DECLARE
        conflicting TEXT;
    BEGIN
        SELECT string_agg(e, ', ')
        INTO conflicting
        FROM (SELECT lower(email) AS e
              FROM users
              GROUP BY lower(email)
              HAVING count(*) > 1) d;

        IF conflicting IS NOT NULL THEN
            RAISE EXCEPTION
                'V4 dừng lại để BẢO VỆ DỮ LIỆU: các email sau đang có nhiều tài khoản chỉ khác chữ hoa/thường: %. Hãy gộp hoặc xoá thủ công các tài khoản trùng rồi chạy lại migration.',
                conflicting;
        END IF;
    END
$$;

UPDATE users
SET email = lower(email)
WHERE email <> lower(email);

-- Chốt chặn ở tầng CSDL: không bao giờ có hai tài khoản cùng hộp thư.
CREATE UNIQUE INDEX ux_users_email_lower ON users (lower(email));

-- ---------------------------------------------------------------------------
-- 4. Tài khoản GOOGLE không được mang cờ bắt buộc đổi mật khẩu
-- ---------------------------------------------------------------------------
-- (Google không có mật khẩu để đổi → cờ này sẽ khoá tài khoản vĩnh viễn.)
UPDATE users
SET must_change_password = false
WHERE provider = 'GOOGLE'
  AND must_change_password;

ALTER TABLE users
    ADD CONSTRAINT chk_users_google_not_forced
        CHECK (provider <> 'GOOGLE' OR must_change_password = false);

-- Tài khoản GOOGLE cũng không có mật khẩu tạm.
ALTER TABLE users
    ADD CONSTRAINT chk_users_google_no_temp_password
        CHECK (provider <> 'GOOGLE' OR temp_password_hash IS NULL);
