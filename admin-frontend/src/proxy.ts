import { NextResponse } from "next/server";
import { auth } from "@/auth";

const ADMIN_PREFIX = "/admin";
/** Cửa đăng nhập riêng của khu quản trị — phải để lọt, nếu chặn sẽ thành vòng lặp. */
const ADMIN_LOGIN_PATH = "/admin/login";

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
 * mới được đi qua. /admin/login là lối thoát: đăng nhập lại sẽ nhận JWT mới với
 * cờ đúng (hoặc bấm Đăng xuất). /api/auth bắt buộc phải có để signOut() hoạt động.
 */
const FORCE_CHANGE_ALLOWLIST = [CHANGE_PASSWORD_PATH, "/api/auth", ADMIN_LOGIN_PATH];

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

  // 2. Trang đổi mật khẩu yêu cầu đã đăng nhập.
  if (matchesPrefix(pathname, CHANGE_PASSWORD_PATH)) {
    if (!isLoggedIn) {
      return NextResponse.redirect(new URL(ADMIN_LOGIN_PATH, req.nextUrl.origin));
    }
    return NextResponse.next();
  }

  // 3. Khu quản trị: chỉ STAFF / MANAGER được vào.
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

  return NextResponse.next();
});

export const config = {
  matcher: ["/admin/:path*", "/change-password/:path*"],
};
