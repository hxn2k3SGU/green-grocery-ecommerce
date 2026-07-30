import { connection } from "next/server";

/**
 * Đăng nhập bằng Google đã được cấu hình hay chưa.
 *
 * Vì sao cần kiểm tra TRƯỚC khi gọi signIn("google"):
 * @auth/core KHÔNG kiểm tra clientId có tồn tại hay không. Khi AUTH_GOOGLE_ID
 * chưa được điền, nó vẫn dựng URL uỷ quyền với `client_id=undefined` rồi chuyển
 * hướng người dùng sang Google — và Google hiện trang lỗi "invalid_client" bằng
 * tiếng Anh của họ. Auth.js không bao giờ sinh mã lỗi "Configuration" trong luồng
 * này, nên bảng thông báo tiếng Việt trong src/lib/authErrors.ts không được dùng tới.
 * Cách duy nhất để người dùng thấy giải thích tử tế là chặn ngay ở giao diện.
 *
 * Vì sao KHÔNG dùng NEXT_PUBLIC_:
 * biến NEXT_PUBLIC_ bị nhúng thẳng vào bundle JavaScript gửi cho trình duyệt và
 * phải khai trùng lặp với AUTH_GOOGLE_ID. Đọc ở server component rồi truyền
 * xuống dưới dạng prop boolean chỉ để lộ đúng một bit "bật/tắt", không lộ key.
 *
 * `await connection()` ép trang render động, nhờ đó process.env được đọc lúc
 * CHẠY chứ không phải lúc `next build`. Không có nó, trang login/register sẽ bị
 * prerender tĩnh và giữ mãi giá trị tại thời điểm build — người dùng điền key
 * xong khởi động lại server vẫn thấy nút Google bị vô hiệu hoá.
 */
export async function isGoogleSignInEnabled(): Promise<boolean> {
  await connection();
  // Cần CẢ HAI: thiếu secret thì bước đổi mã (callback) mới hỏng, lỗi còn khó hiểu hơn.
  return hasValue(process.env.AUTH_GOOGLE_ID) && hasValue(process.env.AUTH_GOOGLE_SECRET);
}

/** Biến môi trường bỏ trống hoặc chỉ có khoảng trắng đều coi như chưa cấu hình. */
function hasValue(value: string | undefined): boolean {
  return typeof value === "string" && value.trim().length > 0;
}
