# Tạp Hóa Xanh Online

Hệ thống bán hàng tạp hóa gồm **hai website riêng biệt** dùng chung một backend: web khách hàng và web quản trị (admin + nhân viên). Next.js (App Router) + Tailwind CSS ở frontend, Spring Boot REST API ở backend, PostgreSQL, thanh toán VNPay, đăng nhập qua NextAuth.js (Auth.js v5).

## Cấu trúc dự án

```
INTERN1/
├── frontend/           Web KHÁCH HÀNG — Next.js 16, cổng 3000
├── admin-frontend/     Web QUẢN TRỊ (admin + nhân viên) — Next.js 16, cổng 3001
├── backend/            Spring Boot 3.4 (Java 21) REST API, cổng 8080
├── docker-compose.yml  PostgreSQL (+ pgAdmin tùy chọn)
├── ARCHITECTURE.md      Quy ước phân lớp và phụ thuộc giữa các tầng
└── README.md
```

Hai web frontend là hai ứng dụng Next.js độc lập (mỗi bên tự `npm install`, tự chạy, tự build). Phiên đăng nhập của hai web **tách biệt hoàn toàn** — cookie của web quản trị dùng tên riêng (`taphoa-admin.*`) nên đăng nhập bên này không ảnh hưởng bên kia.

Chi tiết cách tổ chức backend, frontend và database xem tại [ARCHITECTURE.md](ARCHITECTURE.md).

## Yêu cầu môi trường

- Node.js 20+
- Java 21+
- Docker Desktop
- (Không bắt buộc) Maven — dự án dùng Maven Wrapper (`mvnw`)

## Chạy dự án lần đầu

### 1. Khởi động PostgreSQL

```bash
docker compose up -d postgres
```

Postgres chạy ở cổng host **5434** (không phải 5432 mặc định — máy này đã có Postgres khác chiếm cổng 5432/5433) — database `taphoa`, user/pass `taphoa`/`taphoa`.

> Tùy chọn: chạy thêm pgAdmin để xem DB qua UI: `docker compose --profile tools up -d pgadmin` → http://localhost:5050 (admin@taphoa.local / admin)

### 2. Chạy Backend (Spring Boot)

```bash
cd backend
./mvnw spring-boot:run
```

Backend chạy ở http://localhost:8080. Flyway sẽ tự động tạo schema + seed dữ liệu mẫu khi khởi động lần đầu. Các biến môi trường (JWT secret, VNPay...) xem `backend/.env.example` — giá trị mặc định trong `application.yml` đã khớp sẵn với `docker-compose.yml` nên không cần cấu hình gì thêm để chạy dev, **trừ** ba trường hợp:

- **Thanh toán VNPay**: cần đăng ký tài khoản sandbox tại https://sandbox.vnpayment.vn để lấy `TAPHOA_VNPAY_TMN_CODE` / `TAPHOA_VNPAY_HASH_SECRET`.
- **Đăng nhập bằng Google**: cần `TAPHOA_GOOGLE_CLIENT_ID` — xem mục [Cấu hình đăng nhập bằng Google](#cấu-hình-đăng-nhập-bằng-google).
- **Gửi email mật khẩu tạm (quên mật khẩu)**: cần nhóm biến `TAPHOA_MAIL_*` — xem mục [Cấu hình Gmail SMTP](#cấu-hình-gmail-smtp-để-gửi-mật-khẩu-tạm).

> Spring Boot **không** tự nạp file `.env`. Trên Windows, cách nhanh nhất là nạp `backend/.env.example` (sau khi điền giá trị) vào phiên PowerShell hiện tại — câu lệnh có sẵn ở đầu file đó — rồi mới chạy `./mvnw spring-boot:run` trong cùng cửa sổ terminal.

### 3. Chạy web khách hàng (cổng 3000)

```bash
cd frontend
npm install
npm run dev
```

Tạo `frontend/.env.local` với nội dung tối thiểu:

```bash
AUTH_SECRET=<chạy: npx auth secret>
NEXT_PUBLIC_API_URL=http://localhost:8080/api
NEXT_PUBLIC_ADMIN_URL=http://localhost:3001
```

Web khách chạy ở http://localhost:3000. Nếu muốn bật nút "Đăng nhập bằng Google", điền thêm `AUTH_GOOGLE_ID` và `AUTH_GOOGLE_SECRET` vào `.env.local` — xem mục [Cấu hình đăng nhập bằng Google](#cấu-hình-đăng-nhập-bằng-google). Mỗi lần sửa `.env.local` phải **tắt và chạy lại** `npm run dev` thì biến mới có hiệu lực.

### 4. Chạy web quản trị (cổng 3001)

```bash
cd admin-frontend
npm install
npm run dev
```

Tạo `admin-frontend/.env.local` với nội dung tối thiểu:

```bash
AUTH_SECRET=<chạy: npx auth secret — nên khác với web khách>
NEXT_PUBLIC_API_URL=http://localhost:8080/api
NEXT_PUBLIC_SITE_URL=http://localhost:3001
```

Web quản trị chạy ở http://localhost:3001 — mở trang gốc sẽ tự chuyển về `/admin/login`.

### Tài khoản mặc định

Khi backend khởi động lần đầu, hai tài khoản khu quản trị được tạo sẵn. Cả hai đăng nhập tại **http://localhost:3001/admin/login** (web quản trị riêng, không dùng chung form đăng nhập của khách):

| Vai trò | Tài khoản | Vào thẳng trang |
| --- | --- | --- |
| **Quản lý** (`MANAGER`) | `admin@taphoa.vn` / `Admin@123` | `/admin/stats` |
| **Nhân viên** (`STAFF`) | `nhanvien@taphoa.vn` / `Staff@123` | `/admin/pos` |

Tài khoản khách hàng: tự đăng ký tại http://localhost:3000/register.

Quản lý có thể tạo thêm nhân viên tại `/admin/employees` — mỗi nhân viên được mở một tài khoản đăng nhập riêng ngay lúc tạo.

### Phân quyền khu quản trị

Hai vai trò có phạm vi tách bạch, **không lồng nhau**:

| Chức năng | Nhân viên | Quản lý |
| --- | :---: | :---: |
| Bán hàng tại quầy (`/admin/pos`) | ✅ | — |
| Quản lý hoá đơn (`/admin/orders`) | ✅ | — |
| Xem tồn kho (`/admin/inventory`) | ✅ | ✅ |
| Quản lý nhân viên (`/admin/employees`) | — | ✅ |
| Bảng lương (`/admin/salaries`) | — | ✅ |
| Thống kê doanh số & lợi nhuận (`/admin/stats`) | — | ✅ |
| Nhà cung cấp (`/admin/suppliers`) | — | ✅ |
| Phiếu nhập hàng (`/admin/purchases`) | — | ✅ |
| Sản phẩm, danh mục, khuyến mãi | — | ✅ |

Hai điểm đáng lưu ý:

- **Tồn kho là chức năng chung nhưng dữ liệu khác nhau**: quản lý thấy thêm cột *Giá vốn* và ô *Giá trị tồn kho*, nhân viên chỉ thấy số lượng. Việc cắt bớt làm ở **tầng server** (`InventoryService` trả `null`), không phải chỉ ẩn trên giao diện — mở tab Network cũng không đọc được.
- **Nguồn sự thật của bảng phân quyền là `SecurityConfig.java`** (chặn theo đường dẫn) cộng `@PreAuthorize` trên từng controller. `proxy.ts` ở frontend chỉ lo điều hướng cho mượt: đi lạc sang khu của vai trò kia thì bị đưa về trang chủ của mình, chứ không phải lớp bảo vệ.

Muốn cho quản lý làm được cả việc của nhân viên thì sửa một dòng trong `SecurityConfig.java`:

```java
// từ
.requestMatchers("/api/admin/pos/**", "/api/admin/orders/**").hasRole("STAFF")
// thành
.requestMatchers("/api/admin/pos/**", "/api/admin/orders/**").hasAnyRole("STAFF", "MANAGER")
```

rồi bỏ hai đường dẫn tương ứng khỏi `STAFF_ONLY_PREFIXES` trong `admin-frontend/src/proxy.ts`, và thêm `"MANAGER"` vào `roles` của hai mục menu trong `AdminSidebar.tsx`.

## Cấu hình đăng nhập bằng Google

Tính năng "Đăng nhập bằng Google" cần một cặp **Client ID / Client Secret** do bạn tự tạo trên Google Cloud Console (miễn phí, không cần thẻ tín dụng). Chưa có key thì phần còn lại của web vẫn chạy bình thường — chỉ nút đăng nhập Google là không dùng được. Làm lần lượt 4 bước sau, mất khoảng 5–10 phút.

> Google thỉnh thoảng đổi tên/vị trí các mục trong Console (ví dụ "OAuth consent screen" có thể nằm dưới nhánh **Google Auth Platform** với tên **Branding** / **Audience**). Tên mục có thể khác chút, nhưng **thông tin cần điền thì vẫn y hệt** hướng dẫn dưới đây.

### Bước 1 — Tạo project

1. Mở https://console.cloud.google.com và đăng nhập bằng tài khoản Google của bạn.
2. Bấm ô chọn project ở thanh trên cùng (cạnh chữ "Google Cloud") → **New Project**.
3. Đặt tên bất kỳ, ví dụ `taphoa-xanh` → **Create**, chờ vài giây.
4. Bấm lại ô chọn project ở thanh trên cùng và **chọn đúng project vừa tạo**. Bước này rất hay bị quên: nếu đang đứng ở project khác thì key tạo ra sẽ nằm nhầm chỗ.

### Bước 2 — Khai báo màn hình xin quyền (OAuth consent screen)

1. Menu trái → **APIs & Services** → **OAuth consent screen**.
2. Chọn **External** → **Create**. (Mục *Internal* chỉ dùng được nếu bạn có tài khoản Google Workspace của tổ chức.)
3. Điền tối thiểu 3 ô bắt buộc rồi **Save and Continue**:
   - *App name*: `Tạp Hóa Xanh`
   - *User support email*: email của bạn
   - *Developer contact information*: cũng email của bạn
4. Màn hình *Scopes*: **không cần thêm gì**, bấm **Save and Continue**. Ứng dụng chỉ dùng thông tin hồ sơ cơ bản (email, họ tên, ảnh đại diện) mà Google cấp sẵn.
5. Màn hình **Test users** → **Add users** → thêm **chính địa chỉ Gmail bạn sẽ dùng để đăng nhập thử** (thêm được nhiều email nếu cần cho đồng nghiệp test).
   > App đang ở chế độ **Testing** nên **chỉ những email có trong danh sách này mới đăng nhập được**. Thiếu bước này, khi bấm đăng nhập Google bạn sẽ gặp màn hình chặn kiểu *"Access blocked: … has not completed the Google verification process"*.
6. **Save and Continue** → **Back to Dashboard**.

### Bước 3 — Tạo OAuth client ID

1. Menu trái → **APIs & Services** → **Credentials**.
2. Bấm **+ Create Credentials** → **OAuth client ID**.
3. *Application type*: chọn **Web application**. Đặt tên tuỳ ý, ví dụ `taphoa-web-local`.
4. Mục **Authorized JavaScript origins** → **+ Add URI** → điền chính xác:

   ```
   http://localhost:3000
   ```

5. Mục **Authorized redirect URIs** → **+ Add URI** → điền chính xác:

   ```
   http://localhost:3000/api/auth/callback/google
   ```

   ⚠️ **Đây là ô hay điền sai nhất.** Google so khớp chuỗi này **từng ký tự một**, sai một chi tiết là đăng nhập sẽ dừng ở trang lỗi `Error 400: redirect_uri_mismatch`. Kiểm tra kỹ:
   - `http://` chứ không phải `https://` (môi trường dev chạy HTTP)
   - cổng `3000`, không phải `8080` — đây là địa chỉ của **frontend**, không phải backend
   - đường dẫn đúng là `/api/auth/callback/google` (quy ước của NextAuth), không phải `/auth/callback` hay `/api/auth/google`
   - **không** có dấu `/` ở cuối, không có khoảng trắng thừa khi copy-paste
   - `localhost` chứ không phải `127.0.0.1` (nếu bạn quen mở web bằng `127.0.0.1:3000` thì phải thêm một URI riêng cho nó)

6. Bấm **Create**. Google hiện một hộp thoại chứa **Client ID** (dạng `123456789-abcxyz.apps.googleusercontent.com`) và **Client Secret** (dạng `GOCSPX-...`). Có thể xem lại bất cứ lúc nào trong **Credentials** → bấm vào tên client vừa tạo.

### Bước 4 — Điền key vào dự án

| Biến | Khai báo ở đâu | Giá trị |
| --- | --- | --- |
| `AUTH_GOOGLE_ID` | `frontend/.env.local` | Client ID |
| `AUTH_GOOGLE_SECRET` | `frontend/.env.local` | Client Secret |
| `TAPHOA_GOOGLE_CLIENT_ID` | biến môi trường của backend | **cùng** Client ID ở trên |

`frontend/.env.local`:

```bash
AUTH_GOOGLE_ID=123456789-abcxyz.apps.googleusercontent.com
AUTH_GOOGLE_SECRET=GOCSPX-xxxxxxxxxxxxxxxxxxxx
```

Backend (nạp qua biến môi trường, xem `backend/.env.example`):

```bash
TAPHOA_GOOGLE_CLIENT_ID=123456789-abcxyz.apps.googleusercontent.com
```

> **Vì sao Client ID phải điền ở CẢ hai nơi?** Frontend dùng nó để mở màn hình đăng nhập của Google và nhận về một *ID token*. Frontend gửi token đó xuống backend (`POST /api/auth/google`), và backend **tự kiểm tra lại chữ ký + trường `aud` (audience) của token** để chắc chắn token này được Google cấp cho đúng ứng dụng của mình, chứ không phải token của một app khác bị mang sang dùng lại. Không có Client ID ở backend thì không kiểm tra được. **Client Secret thì ngược lại: chỉ frontend cần, tuyệt đối không đưa vào code hay repo công khai.**

Sửa xong env, **khởi động lại cả backend lẫn frontend** rồi thử đăng nhập.

**Lưu ý về tài khoản trùng email**: nếu email Google của bạn **đã từng đăng ký bằng mật khẩu** trên web này, hệ thống sẽ **cố tình chặn** và báo *"Email này đã được đăng ký bằng mật khẩu. Vui lòng đăng nhập bằng email và mật khẩu."* (HTTP 409). Đây là hành vi có chủ đích, không phải lỗi: hệ thống **không tự động gộp** hai tài khoản, vì làm vậy sẽ cho phép chiếm tài khoản nếu ai đó tạo được email trùng.

## Cấu hình Gmail SMTP để gửi mật khẩu tạm

Chức năng "Quên mật khẩu" gửi **email thật** qua Gmail. Gmail không cho ứng dụng đăng nhập bằng mật khẩu thường nữa, nên phải tạo một **App Password** (mật khẩu ứng dụng) 16 ký tự.

### Bước 1 — Bật xác thực 2 bước

1. Mở https://myaccount.google.com/security.
2. Mục **2-Step Verification** (Xác minh 2 bước) → bật theo hướng dẫn (thường là xác nhận qua số điện thoại).

> Bắt buộc phải làm bước này trước. Nếu tài khoản chưa bật xác minh 2 bước, trang tạo App Password sẽ **không tồn tại** (báo lỗi hoặc chuyển hướng đi chỗ khác).

### Bước 2 — Tạo App Password

1. Mở https://myaccount.google.com/apppasswords.
2. Nhập tên gợi nhớ, ví dụ `Taphoa SMTP` → **Create**.
3. Google hiện một chuỗi **16 ký tự** dạng `abcd efgh ijkl mnop`. **Copy ngay** — đóng hộp thoại là không xem lại được nữa (chỉ có thể xoá và tạo cái mới).
4. Khi điền vào biến môi trường, **bỏ hết khoảng trắng**: `abcdefghijklmnop`.

> ❗ **KHÔNG dùng mật khẩu Gmail thường của bạn.** Google đã chặn "less secure apps" từ 2022, dùng mật khẩu thường sẽ luôn bị từ chối với lỗi 535. Phải là App Password 16 ký tự.

### Bước 3 — Điền biến môi trường cho backend

```bash
TAPHOA_MAIL_HOST=smtp.gmail.com
TAPHOA_MAIL_PORT=587
TAPHOA_MAIL_USERNAME=ban@gmail.com          # Gmail của bạn
TAPHOA_MAIL_PASSWORD=abcdefghijklmnop       # App Password 16 ký tự, đã bỏ khoảng trắng
TAPHOA_MAIL_FROM=ban@gmail.com              # nên để trùng TAPHOA_MAIL_USERNAME
TAPHOA_MAIL_ENABLED=true                    # false = không gửi email thật
```

Khởi động lại backend sau khi điền. Đặt `TAPHOA_MAIL_ENABLED=false` khi làm việc offline hoặc khi không muốn gửi email thật — luồng quên mật khẩu vẫn chạy, chỉ không có thư đi ra.

### Mẹo xử lý sự cố

| Hiện tượng | Nguyên nhân & cách xử lý |
| --- | --- |
| Không thấy thư trong Inbox | Kiểm tra thư mục **Spam** và tab **Quảng cáo/Promotions**. Thư gửi từ Gmail cá nhân rất hay bị xếp vào Spam ở những lần đầu — đánh dấu "Không phải spam" để các lần sau vào thẳng Inbox. |
| Log backend báo `535-5.7.8 Username and Password not accepted` | **Sai App Password.** Thường do: dùng nhầm mật khẩu Gmail thường, copy thiếu ký tự, hoặc quên bỏ khoảng trắng giữa 4 nhóm. Tạo lại App Password mới và điền lại. |
| Gửi mãi rồi timeout / `Connection timed out` | Cổng **587** bị firewall hoặc mạng công ty/trường học chặn. Thử mạng khác (ví dụ phát 4G từ điện thoại) để xác nhận. |
| Thư đi nhưng người gửi hiện sai địa chỉ | Gmail chỉ cho gửi dưới đúng địa chỉ đã xác thực. Để `TAPHOA_MAIL_FROM` **trùng** với `TAPHOA_MAIL_USERNAME`. |

> Ghi chú: cổng **587** dùng **STARTTLS** — kết nối mở dạng thường rồi mới nâng cấp lên mã hoá TLS. Đây là cổng chuẩn khuyến nghị của Gmail và là cấu hình mà dự án này dùng.

## Luồng "Quên mật khẩu"

```
1. Khách bấm "Quên mật khẩu?" ở trang /login
        ↓
2. Nhập email  →  POST /api/auth/forgot-password
        ↓
3. Backend LUÔN trả 200 kèm cùng một câu thông báo,
   kể cả khi email không tồn tại  (chống dò xem email nào đã đăng ký)
        ↓   (chỉ khi email có thật và là tài khoản đăng ký bằng mật khẩu)
4. Sinh mật khẩu tạm 10 ký tự ngẫu nhiên (SecureRandom)
   → lưu dạng băm BCrypt  →  bật cờ must_change_password = true
   → gửi email chứa mật khẩu tạm
        ↓
5. Khách mở hộp thư, đăng nhập bằng mật khẩu tạm
        ↓
6. Hệ thống BẮT BUỘC chuyển sang trang đổi mật khẩu.
   Mọi API khác đều bị chặn ngay tại SERVER với lỗi 403 —
   không chỉ chặn ở giao diện.
        ↓
7. Đổi mật khẩu thành công → tắt cờ must_change_password → tự động ĐĂNG XUẤT
        ↓
8. Khách đăng nhập lại bằng mật khẩu MỚI → dùng web bình thường
```

**Ba trường hợp ở bước 3–4** — người dùng nhìn thấy y hệt nhau, nhưng backend xử lý khác nhau:

| Email nhập vào | Backend làm gì |
| --- | --- |
| Tài khoản đăng ký bằng mật khẩu (`provider = LOCAL`) | Sinh mật khẩu tạm, bật `must_change_password`, gửi email chứa mật khẩu tạm |
| Tài khoản đăng nhập bằng Google (`provider = GOOGLE`) | **Không đổi gì cả** (tài khoản này vốn không có mật khẩu), chỉ gửi email nhắc "tài khoản này đăng nhập bằng Google" |
| Email không tồn tại | Không làm gì, **không** gửi email |

**Vì sao luôn trả về 200 giống nhau?** Nếu báo "email không tồn tại", kẻ xấu có thể dò lần lượt hàng loạt email để biết ai đã là khách hàng của shop. Câu trả lời đồng nhất khiến việc dò trở nên vô nghĩa.

**Chặn ở server (bước 6) — đây là phần bảo mật cốt lõi.** Khi tài khoản đang ở trạng thái `must_change_password = true`, mọi request kèm token đó chỉ được đi qua đúng những cửa sau:

- `PUT /api/users/me/password` — để đổi mật khẩu
- `GET /api/users/me` — để giao diện lấy thông tin hiển thị
- mọi endpoint dưới `/api/auth/**`
- các endpoint GET công khai (danh sách sản phẩm, danh mục)

Tất cả request còn lại (đặt hàng, xem đơn, thao tác quản trị...) bị trả **403** kèm thông báo *"Vui lòng đổi mật khẩu trước khi tiếp tục sử dụng."* Chặn ở giao diện là **chưa đủ** — người dùng vẫn có thể gọi thẳng API bằng token đó, nên chốt chặn thật nằm ở server.

### Các endpoint liên quan

| Endpoint | Quyền | Ghi chú |
| --- | --- | --- |
| `POST /api/auth/forgot-password` | Công khai | Body `{ "email": "..." }` — luôn trả 200 với cùng một thông báo |
| `POST /api/auth/google` | Công khai | Body `{ "idToken": "..." }` — 401 nếu token không hợp lệ, **409** nếu email đã đăng ký bằng mật khẩu |
| `POST /api/auth/login` | Công khai | Response `user` nay có thêm `provider` và `mustChangePassword` |
| `GET /api/users/me` | Đăng nhập | Response có thêm `provider`, `mustChangePassword`, `avatarUrl` |
| `PUT /api/users/me/password` | Đăng nhập | Đổi thành công sẽ tắt cờ `mustChangePassword`; tài khoản Google gọi vào sẽ nhận 400 *"Tài khoản đăng nhập bằng Google không có mật khẩu để đổi."* |

## Tính năng

**Khách hàng**: trang chủ (banner, danh mục, sản phẩm nổi bật) · danh sách sản phẩm (lọc theo danh mục/giá, sắp xếp, phân trang) · chi tiết sản phẩm (gallery ảnh, thêm giỏ hàng) · giỏ hàng (Zustand + localStorage) · đăng ký/đăng nhập (NextAuth.js + JWT backend) · **đăng nhập bằng Google** · **quên mật khẩu** (nhận mật khẩu tạm qua email, bắt buộc đổi ngay ở lần đăng nhập kế tiếp) · checkout (COD hoặc VNPay) · lịch sử đơn hàng.

**Khu quản trị** (`/admin`, đăng nhập tại `/admin/login`) — xem [bảng phân quyền](#phân-quyền-khu-quản-trị). Màn hình bán tại quầy hỗ trợ tiền mặt và VNPay:

- **Nhân viên**: màn hình bán hàng tại quầy (tìm sản phẩm, thêm vào hoá đơn, thanh toán tiền mặt — trừ tồn kho ngay) · quản lý hoá đơn cả hai kênh website/tại quầy, đổi trạng thái, huỷ đơn (hoàn hàng về kho) · xem tồn kho.
- **Quản lý**: thống kê doanh số & lợi nhuận theo kỳ (doanh thu, giá vốn, lãi gộp, quỹ lương, lãi ròng, biểu đồ theo ngày, top sản phẩm, tách theo kênh bán) · CRUD nhân viên kèm mở tài khoản đăng nhập · bảng lương theo tháng (lập hàng loạt, thưởng/khấu trừ, đánh dấu đã trả) · CRUD nhà cung cấp · phiếu nhập hàng (nháp → nhận hàng, cộng tồn kho và tính lại giá vốn bình quân gia quyền) · CRUD sản phẩm kèm upload ảnh · CRUD danh mục · quản lý mã khuyến mãi · xem tồn kho kèm giá vốn.

**Trợ lý mua sắm (chatbox)**: nút nổi góc dưới phải trên mọi trang khách hàng. Gõ tự nhiên kiểu "gợi ý cho tôi sản phẩm dưới 200k", "bánh kẹo giá rẻ", "đồ uống từ 50k đến 150k", "tìm nước mắm" — bot sẽ tự hiểu khoảng giá / danh mục / từ khóa / sắp xếp và trả về sản phẩm phù hợp ngay trong khung chat. Đây là bộ xử lý quy tắc (rule-based NLU) viết riêng cho tiếng Việt, **không gọi API AI ngoài** nên chạy tức thì và không tốn phí — xem `backend/.../chat/ChatIntentParser.java`.

## Ghi chú kỹ thuật

- **Cổng Postgres 5434**: máy dev này có sẵn Postgres native (5432) và một container Postgres của dự án khác (5433) đang chạy, nên container của dự án này dùng 5434 để tránh xung đột. Đổi lại trong `docker-compose.yml` + `TAPHOA_DB_PORT` nếu môi trường khác không bị trùng cổng.
- **Biến môi trường backend có tiền tố `TAPHOA_`**: tránh trùng với các biến `DB_USER`/`DB_PASS` đã tồn tại sẵn trong môi trường hệ thống (từ dự án khác). Các biến mới cho tính năng đăng nhập Google / gửi email cũng theo quy ước này: `TAPHOA_GOOGLE_CLIENT_ID`, `TAPHOA_MAIL_*`.
- **Migration Flyway chỉ thêm mới, không sửa file cũ**: `V1__init_schema.sql` và `V2__seed_data.sql` đã chạy trên DB thật nên sửa nội dung sẽ làm Flyway báo lỗi sai checksum. Các cột phục vụ đăng nhập Google / quên mật khẩu (`provider`, `must_change_password`, `avatar_url`, và việc bỏ ràng buộc `NOT NULL` của `password_hash`) được thêm bằng một file migration **mới** (`V3__...sql`).
- **Không tự động liên kết tài khoản Google với tài khoản mật khẩu**: email đã đăng ký bằng mật khẩu mà đăng nhập lại bằng Google sẽ bị chặn với HTTP 409. Tự động gộp là một hướng tấn công chiếm tài khoản, nên ở đây chọn chặn hẳn và báo lỗi rõ ràng cho người dùng.
- **Trạng thái "buộc đổi mật khẩu" được chặn ở server**: token của tài khoản có `must_change_password = true` chỉ gọi được `PUT /api/users/me/password`, `GET /api/users/me`, `/api/auth/**` và các GET công khai; còn lại trả 403. Chặn ở giao diện là chưa đủ vì client có thể gọi thẳng API.
- **Next.js 16**: `params`/`searchParams` trong page/layout là `Promise`, phải `await`. Middleware dùng quy ước mới `proxy.ts` (thay cho `middleware.ts` đã deprecated).
- **`images.dangerouslyAllowLocalIP: true`** trong `next.config.ts`: cần thiết vì backend chạy ở `localhost` (private IP) trong dev, mặc định bị Next.js Image chặn (chống SSRF). Ở production, backend nên chạy sau một domain thật — khi đó có thể bỏ cờ này.
- Ảnh upload từ trang quản trị được lưu vào `backend/uploads/` (local disk, gitignored) và phục vụ tĩnh qua `/uploads/**`.
- Giỏ hàng lưu client-side (Zustand + localStorage), chỉ ghi xuống đơn hàng khi checkout — không có bảng `carts` riêng trong DB.
- Checkout yêu cầu đăng nhập.
- **Giá vốn được chụp lại tại thời điểm bán** (`order_items.unit_cost`), không tra ngược `products.cost_price` khi thống kê. Giá vốn thay đổi theo từng lần nhập hàng, tra ngược sẽ khiến lợi nhuận của đơn hàng cũ tự nhảy số mỗi lần nhập lô mới.
- **Nhập hàng cập nhật giá vốn theo bình quân gia quyền**: `giá vốn mới = (tồn cũ × giá vốn cũ + số nhập × giá nhập) / (tồn cũ + số nhập)`. Lấy thẳng giá lô mới nhất sẽ sai nghiêm trọng — nhập 100 hộp giá 10.000đ rồi nhập thêm 1 hộp giá 20.000đ không thể coi cả 101 hộp có giá vốn 20.000đ.
- **Phiếu nhập đã nhận hàng bị khoá**, không sửa/xoá được: tồn kho đã cộng và giá vốn đã tính theo phiếu đó, cho sửa tiếp sẽ cộng hàng vào kho hai lần.
- **Huỷ đơn hoàn hàng về kho và trả lại lượt dùng mã khuyến mãi.** Chỉ đơn đã huỷ mới xoá hẳn được — xoá thẳng đơn đang hiệu lực vừa làm hụt tồn kho vừa thổi bay doanh thu khỏi báo cáo mà không để lại dấu vết.
- **Hoá đơn bán tại quầy hỗ trợ tiền mặt (`COD`) và VNPay.** Tiền mặt được ghi nhận `COMPLETED + PAID` ngay; VNPay chỉ hoàn tất sau callback hợp lệ. Kênh được lưu bằng `orders.channel = 'POS'`; `orders.user_id` cho phép NULL vì khách vãng lai không có tài khoản, nhưng ràng buộc `chk_orders_online_has_user` bắt buộc đơn ONLINE phải có chủ tài khoản.
- **Lọc theo từ khoá dùng chuỗi rỗng thay vì NULL** (`ProductRepository`): cách viết `:keyword IS NULL OR ...` khiến Hibernate sinh `? is null`, PostgreSQL không suy được kiểu tham số nên coi là `bytea` và câu truy vấn vỡ với `function lower(bytea) does not exist`.

## Kiểm thử

- Backend: `cd backend && ./mvnw clean package` (build production JAR).
- Web khách hàng: `cd frontend && npm run build` (build production, kiểm tra type-check + lint tự động).
- Web quản trị: `cd admin-frontend && npm run build`.
- Đã kiểm thử thủ công toàn bộ luồng: đăng ký/đăng nhập, lọc & tìm sản phẩm, giỏ hàng, checkout COD + VNPay (chữ ký HMAC-SHA512, xác thực callback), lịch sử đơn hàng, và toàn bộ CRUD trang quản trị — bao gồm cả responsive trên mobile viewport.
