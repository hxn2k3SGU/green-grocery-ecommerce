import { redirect } from "next/navigation";
import { auth } from "@/auth";

/**
 * /admin không có nội dung riêng nữa — mỗi vai trò có màn hình chính khác nhau.
 *
 * <p>proxy.ts đã chuyển hướng đường dẫn này, trang đây chỉ là lưới an toàn cho
 * các luồng không đi qua proxy (ví dụ điều hướng phía client trong cùng ứng dụng).
 */
export default async function AdminHomePage() {
  const session = await auth();
  redirect(session?.user?.role === "MANAGER" ? "/admin/stats" : "/admin/pos");
}
