import { Suspense } from "react";
import type { Metadata } from "next";
import LoginForm from "./LoginForm";
import { isGoogleSignInEnabled } from "@/lib/googleAuthConfig";

export const metadata: Metadata = { title: "Đăng nhập" };

/**
 * Server component: đọc biến môi trường AUTH_GOOGLE_* rồi truyền xuống form dưới dạng
 * một bit boolean. Không dùng NEXT_PUBLIC_ để tránh nhúng cấu hình vào bundle trình duyệt.
 */
export default async function LoginPage() {
  const googleEnabled = await isGoogleSignInEnabled();

  return (
    <Suspense>
      <LoginForm googleEnabled={googleEnabled} />
    </Suspense>
  );
}
