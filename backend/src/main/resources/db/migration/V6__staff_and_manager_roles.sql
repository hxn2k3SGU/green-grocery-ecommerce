-- V6: Tách khu quản trị thành hai vai trò — NHÂN VIÊN (STAFF) và QUẢN LÝ (MANAGER).
-- KHÔNG sửa V1..V5 (Flyway kiểm tra checksum) — mọi thay đổi nằm ở file MỚI này.
--
--   Nhân viên : bán hàng tại quầy, xem tồn kho, quản lý hoá đơn
--   Quản lý   : nhân viên + lương, thống kê doanh số/lợi nhuận, xem tồn kho,
--               nhà cung cấp, phiếu nhập hàng, sản phẩm
--
-- Vai trò ADMIN cũ được chuyển thành MANAGER (tập quyền của ADMIN nằm trọn trong
-- MANAGER nên không tài khoản nào bị mất quyền).

-- ---------------------------------------------------------------------------
-- 1. Vai trò
-- ---------------------------------------------------------------------------
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;

UPDATE users SET role = 'MANAGER' WHERE role = 'ADMIN';

ALTER TABLE users
    ADD CONSTRAINT users_role_check CHECK (role IN ('CUSTOMER', 'STAFF', 'MANAGER'));

-- ---------------------------------------------------------------------------
-- 2. Giá vốn — nền tảng để tính "tiền lời"
-- ---------------------------------------------------------------------------
-- cost_price là giá vốn HIỆN TẠI của sản phẩm, được cập nhật mỗi lần nhập hàng
-- theo phương pháp bình quân gia quyền.
ALTER TABLE products
    ADD COLUMN cost_price NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (cost_price >= 0);

-- unit_cost là ẢNH CHỤP giá vốn tại thời điểm bán. Bắt buộc phải chụp lại, không
-- được tra ngược products.cost_price khi thống kê: giá vốn thay đổi theo từng lần
-- nhập, tra ngược sẽ khiến lợi nhuận của đơn hàng cũ tự đổi số mỗi lần nhập hàng mới.
ALTER TABLE order_items
    ADD COLUMN unit_cost NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (unit_cost >= 0);

-- Dữ liệu mẫu chưa có giá vốn thật — tạm ước lượng 70% giá bán để trang thống kê
-- có số liệu xem ngay. Nhập hàng thật sẽ ghi đè bằng giá vốn thực tế.
UPDATE products SET cost_price = ROUND(price * 0.7, 0);
UPDATE order_items SET unit_cost = ROUND(unit_price * 0.7, 0);

-- ---------------------------------------------------------------------------
-- 3. Kênh bán hàng — phân biệt đơn website và hoá đơn bán tại quầy
-- ---------------------------------------------------------------------------
ALTER TABLE orders
    ADD COLUMN channel       VARCHAR(20) NOT NULL DEFAULT 'ONLINE'
        CHECK (channel IN ('ONLINE', 'POS')),
    -- Nhân viên đã lập hoá đơn (NULL với đơn khách tự đặt trên website).
    ADD COLUMN created_by_id BIGINT REFERENCES users (id) ON DELETE SET NULL;

-- Khách mua tại quầy không có tài khoản, nên user_id phải cho phép NULL...
ALTER TABLE orders ALTER COLUMN user_id DROP NOT NULL;

-- ...nhưng đơn đặt trên website thì bắt buộc phải gắn với một tài khoản,
-- nếu không khách sẽ không thấy đơn trong lịch sử mua hàng của mình.
ALTER TABLE orders
    ADD CONSTRAINT chk_orders_online_has_user
        CHECK (channel <> 'ONLINE' OR user_id IS NOT NULL);

CREATE INDEX idx_orders_channel ON orders (channel);
-- Thống kê luôn lọc theo khoảng thời gian nên cần index này.
CREATE INDEX idx_orders_created_at ON orders (created_at);

-- ---------------------------------------------------------------------------
-- 4. Nhân viên
-- ---------------------------------------------------------------------------
-- Tách bảng riêng thay vì nhồi thêm cột vào users: hồ sơ nhân sự (lương, chức vụ,
-- ngày vào làm) chỉ áp dụng cho người làm việc, không liên quan gì tới khách hàng.
CREATE TABLE employees (
    id            BIGSERIAL PRIMARY KEY,
    employee_code VARCHAR(30)   NOT NULL UNIQUE,

    -- Mỗi nhân viên gắn với đúng một tài khoản đăng nhập. Xoá tài khoản thì
    -- hồ sơ nhân sự cũng đi theo.
    user_id       BIGINT        NOT NULL UNIQUE REFERENCES users (id) ON DELETE CASCADE,

    position      VARCHAR(100)  NOT NULL,
    base_salary   NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (base_salary >= 0),
    hired_at      DATE          NOT NULL DEFAULT CURRENT_DATE,

    -- Nghỉ việc thì chuyển INACTIVE chứ không xoá, để bảng lương các tháng cũ còn nguyên.
    status        VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE', 'INACTIVE')),

    note          VARCHAR(500),
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now()
);

CREATE INDEX idx_employees_status ON employees (status);

-- ---------------------------------------------------------------------------
-- 5. Bảng lương theo tháng
-- ---------------------------------------------------------------------------
CREATE TABLE salary_payments (
    id           BIGSERIAL PRIMARY KEY,
    employee_id  BIGINT         NOT NULL REFERENCES employees (id) ON DELETE CASCADE,

    period_month INT            NOT NULL CHECK (period_month BETWEEN 1 AND 12),
    period_year  INT            NOT NULL CHECK (period_year BETWEEN 2000 AND 2100),

    -- Chụp lại lương cơ bản tại thời điểm lập bảng: tăng lương tháng sau không
    -- được phép làm thay đổi bảng lương đã chốt của tháng trước.
    base_salary  NUMERIC(12, 2) NOT NULL CHECK (base_salary >= 0),
    bonus        NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (bonus >= 0),
    deduction    NUMERIC(12, 2) NOT NULL DEFAULT 0 CHECK (deduction >= 0),
    net_amount   NUMERIC(12, 2) NOT NULL CHECK (net_amount >= 0),

    status       VARCHAR(20)    NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'PAID')),
    paid_at      TIMESTAMPTZ,

    note         VARCHAR(500),
    created_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),

    -- Một nhân viên chỉ có một bảng lương cho mỗi tháng — chặn trả lương hai lần.
    CONSTRAINT ux_salary_employee_period UNIQUE (employee_id, period_year, period_month)
);

CREATE INDEX idx_salary_payments_period ON salary_payments (period_year, period_month);

-- ---------------------------------------------------------------------------
-- 6. Nhà cung cấp
-- ---------------------------------------------------------------------------
CREATE TABLE suppliers (
    id             BIGSERIAL PRIMARY KEY,
    name           VARCHAR(200) NOT NULL,
    contact_person VARCHAR(150),
    phone          VARCHAR(20),
    email          VARCHAR(150),
    address        VARCHAR(500),
    tax_code       VARCHAR(50),
    note           VARCHAR(500),
    is_active      BOOLEAN      NOT NULL DEFAULT true,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_suppliers_is_active ON suppliers (is_active) WHERE is_active = true;

-- ---------------------------------------------------------------------------
-- 7. Phiếu nhập hàng
-- ---------------------------------------------------------------------------
CREATE TABLE purchase_orders (
    id            BIGSERIAL PRIMARY KEY,
    code          VARCHAR(30)   NOT NULL UNIQUE,
    supplier_id   BIGINT        NOT NULL REFERENCES suppliers (id) ON DELETE RESTRICT,

    -- DRAFT    : đang soạn, chưa cộng vào kho, còn sửa/xoá được
    -- RECEIVED : đã nhận hàng — đã cộng tồn kho và cập nhật giá vốn, KHOÁ không cho sửa
    -- CANCELLED: huỷ khi chưa nhận
    status        VARCHAR(20)   NOT NULL DEFAULT 'DRAFT'
        CHECK (status IN ('DRAFT', 'RECEIVED', 'CANCELLED')),

    total_amount  NUMERIC(14, 2) NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
    note          VARCHAR(500),
    created_by_id BIGINT REFERENCES users (id) ON DELETE SET NULL,
    received_at   TIMESTAMPTZ,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),

    -- Đã nhận hàng thì bắt buộc phải có mốc thời gian nhận.
    CONSTRAINT chk_purchase_received_at
        CHECK (status <> 'RECEIVED' OR received_at IS NOT NULL)
);

CREATE INDEX idx_purchase_orders_supplier_id ON purchase_orders (supplier_id);
CREATE INDEX idx_purchase_orders_status ON purchase_orders (status);

CREATE TABLE purchase_order_items (
    id                BIGSERIAL PRIMARY KEY,
    purchase_order_id BIGINT         NOT NULL REFERENCES purchase_orders (id) ON DELETE CASCADE,
    product_id        BIGINT         NOT NULL REFERENCES products (id) ON DELETE RESTRICT,

    -- Chép tên sản phẩm để phiếu nhập cũ vẫn đọc được sau khi sản phẩm đổi tên.
    product_name      VARCHAR(200)   NOT NULL,
    quantity          INT            NOT NULL CHECK (quantity > 0),
    unit_cost         NUMERIC(12, 2) NOT NULL CHECK (unit_cost >= 0),
    line_total        NUMERIC(14, 2) NOT NULL CHECK (line_total >= 0)
);

CREATE INDEX idx_purchase_order_items_po_id ON purchase_order_items (purchase_order_id);

-- ---------------------------------------------------------------------------
-- 8. Vài nhà cung cấp mẫu để dùng thử ngay
-- ---------------------------------------------------------------------------
INSERT INTO suppliers (name, contact_person, phone, email, address, tax_code, note)
VALUES
    ('Công ty TNHH Thực phẩm Sài Gòn', 'Nguyễn Văn Bình', '0903111222',
     'kinhdoanh@thucphamsg.vn', '15 Nguyễn Văn Linh, Quận 7, TP.HCM', '0301234567',
     'Chuyên gạo, dầu ăn, gia vị'),
    ('Nhà phân phối Bánh kẹo Miền Nam', 'Trần Thị Hoa', '0912333444',
     'hoa.tran@banhkeomn.vn', '88 Trường Chinh, Tân Bình, TP.HCM', '0302345678',
     'Bánh kẹo, đồ ăn vặt'),
    ('Đại lý Nước giải khát Phú Thịnh', 'Lê Minh Quân', '0987555666',
     'phuthinh.nk@gmail.com', '234 Lý Thường Kiệt, Quận 10, TP.HCM', '0303456789',
     'Nước ngọt, bia, nước suối'),
    ('Hợp tác xã Rau sạch Đà Lạt', 'Phạm Thị Lan', '0938777888',
     'rausach.dalat@gmail.com', 'Thôn Đa Thiện, Phường 8, Đà Lạt', '5800123456',
     'Rau củ quả tươi, giao 3 lần/tuần');
