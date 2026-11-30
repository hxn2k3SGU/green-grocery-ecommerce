import { redirect } from "next/navigation";

/** Web quản trị không có trang chủ riêng — vào thẳng khu /admin. */
export default function RootPage() {
  redirect("/admin");
}
