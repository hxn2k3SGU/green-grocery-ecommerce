-- V5: Mã khuyến mãi (coupon) áp dụng khi thanh toán.
-- KHÔNG sửa V1..V4 (Flyway kiểm tra checksum) — mọi thay đổi nằm ở file MỚI này.

CREATE TABLE coupons (
    id                  BIGSERIAL PRIMARY KEY,
    code                VARCHAR(50)    NOT NULL,
    description         VARCHAR(255),

    -- PERCENT: giảm theo % giá trị hàng. FIXED: giảm thẳng số tiền.
    discount_type       VARCHAR(20)    NOT NULL CHECK (discount_type IN ('PERCENT', 'FIXED')),
    discount_value      NUMERIC(12, 2) NOT NULL CHECK (discount_value > 0),

    -- Trần số tiền được giảm, chỉ có ý nghĩa với loại PERCENT
    -- (ví dụ "giảm 20% nhưng tối đa 50.000đ").
    max_discount_amount NUMERIC(12, 2) CHECK (max_discount_amount IS NULL OR max_discount_amount > 0),

    -- Đơn hàng phải đạt mức này mới dùng được mã.
    min_order_amount    NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (min_order_amount >= 0),

    -- NULL = không giới hạn số lượt dùng.
    usage_limit         INT            CHECK (usage_limit IS NULL OR usage_limit > 0),
    used_count          INT            NOT NULL DEFAULT 0 CHECK (used_count >= 0),

    starts_at           TIMESTAMPTZ,
    expires_at          TIMESTAMPTZ,
    is_active           BOOLEAN        NOT NULL DEFAULT true,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT now()
);

-- Giảm theo phần trăm thì không thể quá 100%.
ALTER TABLE coupons
    ADD CONSTRAINT chk_coupons_percent_range
        CHECK (discount_type <> 'PERCENT' OR discount_value <= 100);

-- Khoảng thời gian hiệu lực phải hợp lý.
ALTER TABLE coupons
    ADD CONSTRAINT chk_coupons_period
        CHECK (starts_at IS NULL OR expires_at IS NULL OR starts_at < expires_at);

-- Mã không phân biệt hoa/thường: "SALE50" và "sale50" là một.
CREATE UNIQUE INDEX ux_coupons_code_upper ON coupons (upper(code));

-- ---------------------------------------------------------------------------
-- Gắn mã giảm giá vào đơn hàng
-- ---------------------------------------------------------------------------
-- Lưu cả coupon_id lẫn coupon_code: id để thống kê, code để đơn hàng cũ vẫn
-- hiển thị đúng mã kể cả khi quản trị viên xoá mã đó về sau.
ALTER TABLE orders
    ADD COLUMN coupon_id       BIGINT REFERENCES coupons (id) ON DELETE SET NULL,
    ADD COLUMN coupon_code     VARCHAR(50),
    ADD COLUMN discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (discount_amount >= 0);

CREATE INDEX idx_orders_coupon_id ON orders (coupon_id);

-- ---------------------------------------------------------------------------
-- Vài mã mẫu để thử ngay
-- ---------------------------------------------------------------------------
INSERT INTO coupons (code, description, discount_type, discount_value,
                     max_discount_amount, min_order_amount, usage_limit, expires_at)
VALUES
    ('CHAOBAN',   'Giảm 10% cho khách mới, tối đa 30.000đ', 'PERCENT', 10, 30000,      0, NULL, now() + interval '90 days'),
    ('GIAM20K',   'Giảm thẳng 20.000đ cho đơn từ 150.000đ', 'FIXED',   20000, NULL, 150000, NULL, now() + interval '90 days'),
    ('SIEUSALE',  'Giảm 25% cho đơn từ 300.000đ, tối đa 100.000đ', 'PERCENT', 25, 100000, 300000, 50, now() + interval '30 days'),
    ('HETLUOT',   'Mã đã dùng hết lượt (để thử trường hợp lỗi)', 'FIXED', 10000, NULL, 0, 1, now() + interval '90 days'),
    ('HETHAN',    'Mã đã hết hạn (để thử trường hợp lỗi)', 'FIXED', 10000, NULL, 0, NULL, now() - interval '1 day');

-- Đẩy mã HETLUOT về trạng thái đã dùng hết.
UPDATE coupons SET used_count = 1 WHERE upper(code) = 'HETLUOT';
