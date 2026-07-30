/**
 * Mã lỗi đăng nhập và thông báo tiếng Việt tương ứng.
 *
 * File này KHÔNG import next-auth để có thể dùng chung cho cả server (src/auth.ts)
 * lẫn client component (trang /login) mà không kéo theo mã phía server.
 *
 * Luồng: callback `signIn` trong src/auth.ts trả về chuỗi
 * `/login?error=<mã>` — Auth.js sẽ chuyển hướng người dùng tới đó.
 * Ngoài ra `pages.error` cũng trỏ về /login nên các mã lỗi mặc định của
 * Auth.js (Configuration, AccessDenied, OAuthCallback...) cũng rơi vào đây.
 */

/** Email đã được đăng ký bằng mật khẩu → backend trả 409, không tự động liên kết. */
export const AUTH_ERROR_GOOGLE_EMAIL_EXISTS = "GoogleEmailExists";

/** Đổi ID token của Google lấy JWT nội bộ thất bại (mạng, 401, backend lỗi...). */
export const AUTH_ERROR_GOOGLE_FAILED = "GoogleSignInFailed";

const MESSAGES: Record<string, string> = {
  [AUTH_ERROR_GOOGLE_EMAIL_EXISTS]:
    "Email này đã được đăng ký bằng mật khẩu. Vui lòng đăng nhập bằng email và mật khẩu.",
  [AUTH_ERROR_GOOGLE_FAILED]:
    "Không thể đăng nhập bằng Google lúc này. Vui lòng thử lại hoặc đăng nhập bằng email và mật khẩu.",
  Configuration:
    "Đăng nhập bằng Google chưa được cấu hình. Vui lòng liên hệ quản trị viên hoặc đăng nhập bằng email và mật khẩu.",
  AccessDenied:
    "Bạn đã từ chối cấp quyền cho ứng dụng nên không thể đăng nhập bằng Google.",
  OAuthSignin: "Không khởi tạo được phiên đăng nhập Google. Vui lòng thử lại.",
  OAuthCallback: "Google trả về phản hồi không hợp lệ. Vui lòng thử lại.",
  OAuthAccountNotLinked:
    "Email này đã được đăng ký bằng mật khẩu. Vui lòng đăng nhập bằng email và mật khẩu.",
  CredentialsSignin: "Email hoặc mật khẩu không đúng.",
  SessionRequired: "Vui lòng đăng nhập để tiếp tục.",
  Verification: "Liên kết đăng nhập đã hết hạn. Vui lòng thử lại.",
};

/** Chuyển mã lỗi trên query string thành câu tiếng Việt cho người dùng. */
export function getAuthErrorMessage(code: string | null | undefined): string | null {
  if (!code) return null;
  return MESSAGES[code] ?? "Đăng nhập không thành công. Vui lòng thử lại.";
}
