# Kiến trúc dự án

Dự án dùng kiến trúc phân lớp theo tính năng (feature-first layered architecture). Mỗi tính năng backend tự chứa lớp API, nghiệp vụ và truy cập dữ liệu; frontend tách route, giao diện, trạng thái và lớp gọi API. Cách bố trí này giữ ranh giới rõ ràng mà không tạo thêm các thư mục chỉ để chứa một file.

## Backend

Mã nguồn nằm tại `backend/src/main/java/com/taphoa/shop`.

Luồng xử lý chuẩn:

```text
HTTP request
  -> Controller (API, kiểm tra request)
  -> Service (nghiệp vụ, transaction)
  -> Repository (truy cập dữ liệu)
  -> Entity/PostgreSQL
```

- Mỗi package như `product`, `order`, `payment`, `inventory` là một module nghiệp vụ.
- `common` chứa response, exception và thành phần dùng chung.
- `config` và `security` chứa cấu hình hạ tầng, xác thực và phân quyền.
- DTO request/response đặt cùng module sử dụng để tránh phụ thuộc vòng và dễ tìm mã nguồn.
- Controller không truy cập Repository trực tiếp; nghiệp vụ và transaction phải nằm ở Service.

## Frontend

Mã nguồn nằm tại `frontend/src`.

Luồng phụ thuộc chuẩn:

```text
app (route/page/layout)
  -> components (giao diện theo tính năng)
  -> hooks/store (trạng thái và điều phối phía trình duyệt)
  -> lib (API client, dịch vụ theo miền, tiện ích)
  -> Backend REST API
```

- `app` chỉ chứa route, layout và các client boundary riêng của route.
- `components/<feature>` chứa UI tái sử dụng hoặc UI đủ lớn để cần kiểm thử/bảo trì riêng.
- `lib/api.ts` là lớp giao tiếp HTTP chung; các file `products.ts`, `orders.ts`, `backoffice.ts`... là gateway theo miền.
- `store` chứa trạng thái toàn cục; `hooks` chứa logic React tái sử dụng; `types` chứa kiểu dùng chung.
- File chỉ được gộp vào `page.tsx` khi nó không tái sử dụng và không làm mất ranh giới Server/Client Component. Các form đăng nhập/đăng ký được giữ riêng vì là Client Component, còn page tương ứng là Server Component.

## Database

Flyway chỉ có hai migration baseline trong `backend/src/main/resources/db/migration`:

- `V1__schema.sql`: extension, bảng, sequence, khóa, constraint và index.
- `V2__data.sql`: dữ liệu nền gồm danh mục, sản phẩm, coupon và nhà cung cấp.

Tài khoản quản lý/nhân viên được `DataSeeder` tạo khi ứng dụng khởi động, vì mật khẩu phải được mã hóa bằng cấu hình hiện hành. Dữ liệu phát sinh như khách hàng, đơn hàng, thanh toán và lịch sử kho không nằm trong file seed.

Sau baseline này, mọi thay đổi database mới phải thêm migration tuần tự từ `V3` trở đi; không chỉnh sửa `V1` hoặc `V2` trên database đã triển khai.
