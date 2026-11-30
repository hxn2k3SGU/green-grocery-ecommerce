import { NextResponse } from "next/server";
import { auth } from "@/auth";
import { adminUrl } from "@/lib/config";

const PROTECTED_PREFIXES = ["/checkout", "/orders", "/account", "/change-password"];
const PUBLIC_EXCEPTIONS = ["/checkout/vnpay-return"];
const CUSTOMER_ONLY_PREFIXES = ["/cart", "/checkout", "/orders"];

/** Trang chủ bên web quản trị của mỗi vai trò nội bộ. */
const STAFF_HOME = "/admin/pos";
const MANAGER_HOME = "/admin/stats";

const CHANGE_PASSWORD_PATH = "/change-password";

/**
 * Khi tài khoản đang ở trạng thái bắt buộc đổi mật khẩu, chỉ những đường dẫn này
 * mới được đi qua.
 *
 * Vì sao danh sách này phải có LỐI THOÁT (/login, /forgot-password):
 * cờ mustChangePassword nằm trong JWT của NextAuth (cookie, hạn 30 ngày), còn
 * nguồn sự thật lại nằm ở backend. Hai bên có thể lệch nhau — ví dụ người dùng
 * đổi mật khẩu xong nhưng đóng tab trước khi signOut() kịp xoá cookie. Nếu lúc đó
 * MỌI đường dẫn đều bị đẩy về /change-password thì người dùng bị nhốt cho tới khi
 * cookie hết hạn. Cho /login và /forgot-password đi qua đảm bảo luôn còn đường ra.
 * /api/auth bắt buộc phải có để signOut() còn hoạt động.
 */
const FORCE_CHANGE_ALLOWLIST = [
  CHANGE_PASSWORD_PATH,
  "/api/auth",
  "/login",
  "/forgot-password",
];

function matchesPrefix(pathname: string, prefix: string): boolean {
  return pathname === prefix || pathname.startsWith(`${prefix}/`);
}

export default auth((req) => {
  const { pathname } = req.nextUrl;
  const isLoggedIn = Boolean(req.auth);
  const role = req.auth?.user?.role;
  const mustChangePassword = req.auth?.user?.mustChangePassword === true;

  // 1. Bắt buộc đổi mật khẩu — luật này ưu tiên cao nhất.
  //    Backend cũng chặn (403) nên đây chỉ là lớp trải nghiệm người dùng.
  if (isLoggedIn && mustChangePassword) {
    if (FORCE_CHANGE_ALLOWLIST.some((prefix) => matchesPrefix(pathname, prefix))) {
      return NextResponse.next();
    }
    return NextResponse.redirect(new URL(CHANGE_PASSWORD_PATH, req.nextUrl.origin));
  }

  if (PUBLIC_EXCEPTIONS.some((path) => pathname.startsWith(path))) {
    return NextResponse.next();
  }

  // Tài khoản nội bộ vẫn được xem cửa hàng/sản phẩm, nhưng không được đi vào
  // giỏ hàng, checkout hay lịch sử đơn cá nhân — đưa họ sang web quản trị.
  // Chặn thật vẫn nằm ở backend.
  if (
    (role === "STAFF" || role === "MANAGER") &&
    CUSTOMER_ONLY_PREFIXES.some((prefix) => matchesPrefix(pathname, prefix))
  ) {
    if (matchesPrefix(pathname, "/orders")) {
      return NextResponse.redirect(adminUrl("/admin/orders"));
    }
    return NextResponse.redirect(adminUrl(role === "MANAGER" ? MANAGER_HOME : STAFF_HOME));
  }

  if (PROTECTED_PREFIXES.some((prefix) => matchesPrefix(pathname, prefix))) {
    if (!isLoggedIn) {
      const loginUrl = new URL("/login", req.nextUrl.origin);
      loginUrl.searchParams.set("callbackUrl", pathname);
      return NextResponse.redirect(loginUrl);
    }
  }

  return NextResponse.next();
});

export const config = {
  matcher: [
    "/cart/:path*",
    "/checkout/:path*",
    "/orders/:path*",
    "/account/:path*",
    "/change-password/:path*",
  ],
};
