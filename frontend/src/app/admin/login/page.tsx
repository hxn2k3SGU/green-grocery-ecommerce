import type { Metadata } from "next";
import { redirect } from "next/navigation";
import { auth } from "@/auth";
import { isBackOffice } from "@/types";
import AdminLoginForm from "./AdminLoginForm";

export const metadata: Metadata = {
  title: "Đăng nhập quản trị",
  // Không để trang quản trị lọt vào kết quả tìm kiếm.
  robots: { index: false, follow: false },
};

/**
 * Cửa vào riêng của khu quản trị.
 *
 * <p>Nằm NGOÀI route group (protected) nên không bị guard của AdminLayout bọc —
 * nếu bị bọc thì người chưa đăng nhập sẽ bị đá từ trang này về chính nó.
 */
export default async function AdminLoginPage() {
  const session = await auth();

  // Đã đăng nhập bằng tài khoản của cửa hàng thì vào thẳng khu làm việc
  // của vai trò đó, không bắt đăng nhập lại.
  if (isBackOffice(session?.user?.role)) {
    redirect(session!.user.role === "MANAGER" ? "/admin/stats" : "/admin/pos");
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-navy-50 px-4 py-12">
      <AdminLoginForm />
    </div>
  );
}
