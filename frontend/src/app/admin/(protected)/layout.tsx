import { redirect } from "next/navigation";
import { auth } from "@/auth";
import AdminSidebar from "@/components/admin/AdminSidebar";
import AdminTopbar from "@/components/admin/AdminTopbar";
import { isBackOffice } from "@/types";
import Providers from "@/components/Providers";

/**
 * Layout cho toàn bộ khu quản trị.
 *
 * <p>Nằm trong route group {@code (protected)} — dấu ngoặc khiến Next.js bỏ tên này
 * khỏi URL, nên /admin/products vẫn giữ nguyên đường dẫn. Mục đích là để trang
 * /admin/login KHÔNG bị layout này bọc: nếu bọc, guard bên dưới sẽ đá người dùng
 * từ trang đăng nhập về chính trang đăng nhập, tạo vòng lặp vô tận.
 *
 * <p>Cửa vào chung cho cả hai vai trò. Việc ai được xem trang nào do proxy.ts
 * điều hướng và backend chặn thật — layout chỉ lọc "có phải người của cửa hàng không".
 */
export default async function AdminLayout({ children }: { children: React.ReactNode }) {
  const session = await auth();

  if (!session || !isBackOffice(session.user.role)) {
    redirect("/admin/login");
  }

  const role = session.user.role as "STAFF" | "MANAGER";

  return (
    <Providers session={session}>
    <div className="flex min-h-screen bg-navy-50/30">
      <AdminSidebar role={role} />
      <div className="flex-1">
        <AdminTopbar />
        <main className="p-6">{children}</main>
      </div>
    </div>
    </Providers>
  );
}
