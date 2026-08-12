import { NextResponse } from "next/server";
import { auth } from "@/auth";

const ADMIN_PREFIX = "/admin";
/** Cửa đăng nhập riêng của khu quản trị — phải để lọt, nếu chặn sẽ thành vòng lặp. */
const ADMIN_LOGIN_PATH = "/admin/login";
const PROTECTED_PREFIXES = ["/checkout", "/orders", "/account", "/change-password"];
const PUBLIC_EXCEPTIONS = ["/checkout/vnpay-return"];
const CUSTOMER_ONLY_PREFIXES = ["/cart", "/checkout", "/orders"];

/**
 * Bảng phân quyền khu quản trị, PHẢI khớp với SecurityConfig ở backend.
 *
 * <p>Lớp này chỉ để trải nghiệm người dùng — chặn thật nằm ở backend. Nếu ai đó
 * gõ thẳng URL của vai trò kia, backend vẫn trả 403 dù proxy có sót.
 */
const STAFF_ONLY_PREFIXES = ["/admin/pos"];
const MANAGER_ONLY_PREFIXES = [
  "/admin/products",
  "/admin/categories",
  "/admin/coupons",
  "/admin/employees",
  "/admin/salaries",
  "/admin/suppliers",
  "/admin/purchases",
  "/admin/stats",
];

/** Trang chủ của mỗi vai trò khi vào /admin hoặc khi đi lạc sang khu của vai trò kia. */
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
 * cookie hết hạn. Cho /login và /forgot-password đi qua đảm bảo luôn còn đường ra:
 *   - /login  : đăng nhập lại → nhận JWT mới với cờ đúng (hoặc bấm Đăng xuất).
 *   - /forgot-password : lấy mật khẩu tạm mới nếu quên luôn mật khẩu vừa đặt.
 * Cả hai trang này đều không có dữ liệu nhạy cảm nên mở ra không làm yếu bảo mật;
 * backend vẫn chặn 403 bằng MustChangePasswordFilter với mọi API khác.
 *
 * /api/auth bắt buộc phải có để signOut() còn hoạt động — nếu chặn cả nó thì
 * người dùng không thoát ra được và sinh vòng lặp chuyển hướng.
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
  // giỏ hàng, checkout hay lịch sử đơn cá nhân. Chặn thật vẫn nằm ở backend.
  if (
    (role === "STAFF" || role === "MANAGER") &&
    CUSTOMER_ONLY_PREFIXES.some((prefix) => matchesPrefix(pathname, prefix))
  ) {
    if (matchesPrefix(pathname, "/orders")) {
      const adminOrderPath = pathname.replace(/^\/orders/, "/admin/orders");
      return NextResponse.redirect(new URL(adminOrderPath, req.nextUrl.origin));
    }
    const home = role === "MANAGER" ? MANAGER_HOME : STAFF_HOME;
    return NextResponse.redirect(new URL(home, req.nextUrl.origin));
  }

  // 2. Khu quản trị có cửa đăng nhập riêng, không dùng chung trang đăng nhập của khách.
  if (pathname.startsWith(ADMIN_PREFIX)) {
    // Chính trang đăng nhập quản trị phải luôn đi qua được, nếu không sẽ tự đẩy
    // chính nó thành vòng lặp vô tận.
    if (matchesPrefix(pathname, ADMIN_LOGIN_PATH)) {
      return NextResponse.next();
    }

    const isStaff = role === "STAFF";
    const isManager = role === "MANAGER";
    if (!isLoggedIn || (!isStaff && !isManager)) {
      return NextResponse.redirect(new URL(ADMIN_LOGIN_PATH, req.nextUrl.origin));
    }

    const home = isManager ? MANAGER_HOME : STAFF_HOME;

    // /admin không có nội dung riêng — mỗi vai trò về trang chủ của mình.
    if (pathname === ADMIN_PREFIX || pathname === `${ADMIN_PREFIX}/`) {
      return NextResponse.redirect(new URL(home, req.nextUrl.origin));
    }

    // Đi lạc sang khu của vai trò kia thì đưa về trang chủ của mình, không
    // đá ra trang đăng nhập — người dùng ĐANG đăng nhập hợp lệ, đá ra sẽ khó hiểu.
    const forbidden = isManager ? STAFF_ONLY_PREFIXES : MANAGER_ONLY_PREFIXES;
    if (forbidden.some((prefix) => matchesPrefix(pathname, prefix))) {
      return NextResponse.redirect(new URL(home, req.nextUrl.origin));
    }

    return NextResponse.next();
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
    /*
     * Chạy trên mọi đường dẫn, TRỪ:
     * - api            : route handler của Next (gồm /api/auth/* của NextAuth)
     * - _next/static   : file tĩnh đã build
     * - _next/image    : ảnh đã tối ưu
     * - uploads        : ảnh sản phẩm
     * - favicon.ico, robots.txt, sitemap.xml : file metadata
     * - mọi file có phần mở rộng (.png, .svg, .css, .js, .woff2 ...)
     */
    "/admin/:path*",
    "/cart/:path*",
    "/checkout/:path*",
    "/orders/:path*",
    "/account/:path*",
    "/change-password/:path*",
  ],
};
