# Tạp Hóa Xanh Online

Hệ thống bán hàng tạp hóa gồm **hai website độc lập dùng chung một backend**:

| Ứng dụng | Công nghệ | Cổng | Dành cho |
| --- | --- | --- | --- |
| `frontend/` — web khách hàng | Next.js 16 + TypeScript + Tailwind CSS v4 | 3000 | Khách xem hàng, đặt mua |
| `admin-frontend/` — web quản trị | Next.js 16 + TypeScript + Tailwind CSS v4 | 3001 | Quản lý + nhân viên |
| `backend/` — REST API | Spring Boot 3.4 (Java 21) + PostgreSQL 16 | 8080 | API chung cho cả hai web |

Đăng nhập qua NextAuth.js (Auth.js v5, hỗ trợ Google), thanh toán VNPay sandbox, email Gmail SMTP. Hai web dùng **cookie phiên riêng biệt** (web quản trị dùng tên `taphoa-admin.*`) nên có thể đăng nhập hai vai trò ở hai tab cùng lúc.

Chi tiết phân lớp backend/frontend/database: xem [ARCHITECTURE.md](ARCHITECTURE.md).

## Yêu cầu môi trường

- Node.js 20+
- Java 21+
- Docker Desktop
- (Không bắt buộc) Maven — dự án dùng Maven Wrapper (`mvnw`)

## Chạy dự án

### 1. PostgreSQL

```bash
docker compose up -d postgres
```

Postgres chạy ở cổng host **5434** — database `taphoa`, user/pass `taphoa`/`taphoa`. (Cổng 5434 để tránh đụng Postgres khác trên máy dev; đổi trong `docker-compose.yml` + `TAPHOA_DB_PORT` nếu cần.)

> Tùy chọn: `docker compose --profile tools up -d pgadmin` → pgAdmin tại http://localhost:5050 (admin@taphoa.local / admin).

### 2. Backend

```bash
cd backend
./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run
```

Flyway tự tạo schema + seed dữ liệu mẫu (54 sản phẩm có ảnh thật, 8 danh mục, tài khoản quản trị) ở lần chạy đầu. Cấu hình mặc định trong `application.yml` khớp sẵn với `docker-compose.yml` — **không cần file env để chạy dev**, trừ 3 tính năng cần key ngoài: [đăng nhập Google](#cấu-hình-đăng-nhập-bằng-google), [VNPay](#cấu-hình-vnpay), [email quên mật khẩu](#cấu-hình-gmail-smtp). Mẫu biến môi trường: `backend/.env.example` (Spring Boot **không** tự nạp file `.env` — nạp vào shell trước khi chạy).

### 3. Web khách hàng (cổng 3000)

```bash
cd frontend
npm install
npm run dev
```

Tạo `frontend/.env.local`:

```bash
AUTH_SECRET=<chạy: npx auth secret>
NEXT_PUBLIC_API_URL=http://localhost:8080/api
NEXT_PUBLIC_ADMIN_URL=http://localhost:3001
```

### 4. Web quản trị (cổng 3001)

```bash
cd admin-frontend
npm install
npm run dev
```

Tạo `admin-frontend/.env.local`:

```bash
AUTH_SECRET=<chạy: npx auth secret — nên khác với web khách>
NEXT_PUBLIC_API_URL=http://localhost:8080/api
NEXT_PUBLIC_SITE_URL=http://localhost:3001
```

Mỗi lần sửa `.env.local` phải **tắt và chạy lại** `npm run dev`. Mọi hằng số cấu hình của frontend đọc tập trung tại `src/lib/config.ts` của từng app.

### Tài khoản mặc định

Seed sẵn khi backend chạy lần đầu, đăng nhập tại **http://localhost:3001/admin/login**:

| Vai trò | Tài khoản | Vào thẳng trang |
| --- | --- | --- |
| Quản lý (`MANAGER`) | `admin@taphoa.vn` / `Admin@123` | `/admin/stats` |
| Nhân viên (`STAFF`) | `nhanvien@taphoa.vn` / `Staff@123` | `/admin/pos` |

Tài khoản khách hàng: tự đăng ký tại http://localhost:3000/register. Quản lý tạo thêm nhân viên tại `/admin/employees` — mỗi nhân viên được mở tài khoản đăng nhập ngay lúc tạo.

## Chức năng theo vai trò

**Khách vãng lai**: xem sản phẩm (lọc, tìm kiếm, phân trang), chi tiết + đánh giá, giỏ hàng (Zustand + localStorage), chatbox trợ lý mua sắm tiếng Việt (rule-based, không gọi AI ngoài — xem `ChatIntentParser.java`), đăng ký/đăng nhập/quên mật khẩu.

**Khách hàng (`CUSTOMER`)**: thêm checkout COD/VNPay, mã khuyến mãi, nút **Mua ngay**, sửa giỏ ngay tại trang thanh toán, lịch sử đơn + hủy đơn + yêu cầu đổi trả, viết đánh giá sản phẩm đã mua, trang tài khoản.

| Chức năng khu quản trị | Nhân viên | Quản lý |
| --- | :---: | :---: |
| Bán hàng tại quầy — POS (`/admin/pos`), tiền mặt + VNPay | ✅ | — |
| Đơn hàng 2 kênh (`/admin/orders`): đổi trạng thái, hủy (hoàn kho), in hoá đơn, xuất CSV | ✅ | ✅ |
| Đổi trả hàng (`/admin/returns`) | ✅ | ✅ |
| Tồn kho (`/admin/inventory`) | ✅ (không thấy giá vốn) | ✅ (kèm giá vốn, kiểm kê) |
| Thống kê doanh số & lợi nhuận (`/admin/stats`) | — | ✅ |
| Sản phẩm, danh mục, khuyến mãi | — | ✅ |
| Phiếu nhập hàng, nhà cung cấp | — | ✅ |
| Nhân viên, bảng lương | — | ✅ |
| Kiểm duyệt đánh giá, nhật ký quản trị | — | ✅ |

Ba điểm thiết kế đáng lưu ý:

- **Chặn thật nằm ở backend** (`SecurityConfig.java` + `@PreAuthorize`). `proxy.ts` ở mỗi frontend chỉ lo điều hướng cho mượt, không phải lớp bảo vệ.
- **Tồn kho chung menu nhưng khác dữ liệu**: nhân viên không thấy giá vốn vì server trả `null` (`InventoryService`) — mở tab Network cũng không đọc được.
- STAFF/MANAGER **không lồng nhau** (quản lý không vào được POS). Muốn quản lý kiêm việc nhân viên: sửa `hasRole("STAFF")` thành `hasAnyRole("STAFF", "MANAGER")` cho `/api/admin/pos/**` trong `SecurityConfig.java`, bỏ đường dẫn tương ứng khỏi `STAFF_ONLY_PREFIXES` trong `admin-frontend/src/proxy.ts`, và thêm `"MANAGER"` vào `roles` của mục menu trong `AdminSidebar.tsx`.

## Cấu hình đăng nhập bằng Google

Cần cặp Client ID/Secret tự tạo trên [Google Cloud Console](https://console.cloud.google.com) (miễn phí). Chưa có key thì web vẫn chạy bình thường, chỉ nút Google không dùng được.

1. **Tạo project** → nhớ **chọn đúng project vừa tạo** ở thanh trên cùng.
2. **OAuth consent screen** → External → điền App name + 2 email → Scopes bỏ qua → **Test users: thêm Gmail bạn sẽ đăng nhập thử** (app ở chế độ Testing nên chỉ email trong danh sách này đăng nhập được).
3. **Credentials → Create Credentials → OAuth client ID** → Web application:
   - Authorized JavaScript origins: `http://localhost:3000`
   - Authorized redirect URIs: `http://localhost:3000/api/auth/callback/google` — Google so khớp **từng ký tự**: đúng `http` (không phải https), cổng `3000` (không phải 8080), đúng đường dẫn NextAuth, không có `/` cuối. Sai là gặp `Error 400: redirect_uri_mismatch`.
4. Điền key vào **cả hai nơi**:

```bash
# frontend/.env.local
AUTH_GOOGLE_ID=123-abc.apps.googleusercontent.com
AUTH_GOOGLE_SECRET=GOCSPX-xxxx

# biến môi trường backend — CÙNG Client ID, không cần Secret
TAPHOA_GOOGLE_CLIENT_ID=123-abc.apps.googleusercontent.com
```

> Vì sao 2 nơi? Frontend dùng Client ID để mở màn hình Google và nhận ID token; backend tự xác minh chữ ký + audience của token đó (`POST /api/auth/google`). Client Secret chỉ frontend cần — tuyệt đối không đưa vào repo.

**Lưu ý trùng email**: email đã đăng ký bằng mật khẩu mà đăng nhập Google sẽ bị chặn 409 có chủ đích — không tự gộp tài khoản vì đó là hướng tấn công chiếm tài khoản.

## Cấu hình VNPay

Đăng ký tài khoản sandbox tại https://sandbox.vnpayment.vn để lấy:

```bash
TAPHOA_VNPAY_TMN_CODE=...
TAPHOA_VNPAY_HASH_SECRET=...
```

Chữ ký HMAC-SHA512, xác thực callback ở backend. URL return mặc định đã trỏ đúng 2 web (checkout → 3000, POS → 3001).

## Cấu hình Gmail SMTP

Chức năng quên mật khẩu gửi **email thật** qua Gmail — phải dùng **App Password 16 ký tự**, không phải mật khẩu Gmail thường (Google đã chặn từ 2022, dùng sẽ lỗi 535):

1. Bật xác minh 2 bước: https://myaccount.google.com/security (bắt buộc trước).
2. Tạo App Password: https://myaccount.google.com/apppasswords → copy ngay chuỗi 16 ký tự, **bỏ hết khoảng trắng**.
3. Biến môi trường backend:

```bash
TAPHOA_MAIL_HOST=smtp.gmail.com
TAPHOA_MAIL_PORT=587          # STARTTLS
TAPHOA_MAIL_USERNAME=ban@gmail.com
TAPHOA_MAIL_PASSWORD=abcdefghijklmnop
TAPHOA_MAIL_FROM=ban@gmail.com    # nên trùng USERNAME
TAPHOA_MAIL_ENABLED=true          # false = không gửi thật (dev offline)
```

Sự cố thường gặp: thư vào **Spam** những lần đầu; lỗi `535` = sai App Password; timeout = cổng 587 bị mạng công ty chặn (thử 4G).

### Luồng quên mật khẩu (tóm tắt)

`POST /api/auth/forgot-password` **luôn trả 200 cùng một thông báo** kể cả email không tồn tại (chống dò email đã đăng ký). Nếu email hợp lệ: sinh mật khẩu tạm 10 ký tự (SecureRandom, lưu BCrypt), bật cờ `must_change_password`, gửi mail. Đăng nhập bằng mật khẩu tạm → **server chặn 403 mọi API** trừ đổi mật khẩu/đăng xuất/GET công khai cho tới khi đổi xong → tự đăng xuất → đăng nhập lại bằng mật khẩu mới. Tài khoản Google gọi quên mật khẩu chỉ nhận mail nhắc "đăng nhập bằng Google".

## Ghi chú kỹ thuật

- **Migration Flyway chỉ thêm file mới, không sửa file cũ** — sửa nội dung file đã chạy sẽ vỡ checksum. Ảnh sản phẩm thật được cập nhật qua `V3__real_product_images.sql` (có guard `LIKE '%loremflickr%'` nên không đè ảnh admin tự upload).
- **Giá vốn chụp tại thời điểm bán** (`order_items.unit_cost`) — không tra ngược `products.cost_price` khi thống kê, tránh lợi nhuận đơn cũ nhảy số khi nhập lô mới.
- **Nhập hàng tính giá vốn bình quân gia quyền**: `(tồn cũ × vốn cũ + nhập × giá nhập) / (tồn cũ + nhập)`. Phiếu đã nhận hàng bị **khóa** — sửa tiếp sẽ cộng kho hai lần.
- **Hủy đơn hoàn kho + trả lượt mã khuyến mãi**; chỉ đơn đã hủy mới xóa hẳn được. Đơn POS cho phép `user_id NULL` (khách vãng lai), nhưng ràng buộc DB bắt đơn ONLINE phải có chủ tài khoản.
- **CORS** mặc định cho phép cả `localhost:3000` và `localhost:3001` (`app.cors.allowed-origins`).
- **Next.js 16**: `params`/`searchParams` là Promise phải `await`; middleware theo quy ước mới `proxy.ts`. `images.dangerouslyAllowLocalIP: true` cần cho dev vì backend ở localhost (bỏ được ở production sau domain thật).
- Ảnh upload từ trang quản trị lưu `backend/uploads/` (gitignored), phục vụ qua `/uploads/**`.
- Lọc từ khoá dùng chuỗi rỗng thay vì NULL (`ProductRepository`) — `:keyword IS NULL` làm PostgreSQL suy kiểu `bytea` và vỡ truy vấn.

## Kiểm thử

```bash
cd backend && ./mvnw clean package     # build production JAR
cd frontend && npm run build           # type-check + lint + build
cd admin-frontend && npm run build
cd frontend && npm run test:e2e        # Playwright E2E (cần cả 3 tầng đang chạy)
```
