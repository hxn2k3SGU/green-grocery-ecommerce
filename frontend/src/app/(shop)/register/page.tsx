import type { Metadata } from "next";
import RegisterForm from "./RegisterForm";
import { isGoogleSignInEnabled } from "@/lib/googleAuthConfig";

export const metadata: Metadata = { title: "Đăng ký tài khoản" };

/** Xem ghi chú ở trang đăng nhập: đọc cấu hình Google phía server, truyền xuống 1 bit boolean. */
export default async function RegisterPage() {
  const googleEnabled = await isGoogleSignInEnabled();
  return <RegisterForm googleEnabled={googleEnabled} />;
}
