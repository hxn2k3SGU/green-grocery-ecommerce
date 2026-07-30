"use client";

import { useState } from "react";
import { signIn } from "next-auth/react";
import { Info } from "lucide-react";
import Button from "@/components/ui/Button";

/** Logo Google vẽ thẳng bằng SVG — không tải ảnh từ CDN bên ngoài. */
function GoogleLogo() {
  return (
    <svg viewBox="0 0 48 48" aria-hidden="true" className="h-5 w-5 shrink-0">
      <path
        fill="#EA4335"
        d="M24 9.5c3.54 0 6.71 1.22 9.21 3.6l6.85-6.85C35.9 2.38 30.47 0 24 0 14.62 0 6.51 5.38 2.56 13.22l7.98 6.19C12.43 13.72 17.74 9.5 24 9.5z"
      />
      <path
        fill="#4285F4"
        d="M46.98 24.55c0-1.57-.15-3.09-.38-4.55H24v9.02h12.94c-.58 2.96-2.26 5.48-4.78 7.18l7.73 6c4.51-4.18 7.09-10.36 7.09-17.65z"
      />
      <path
        fill="#FBBC05"
        d="M10.53 28.59c-.48-1.45-.76-2.99-.76-4.59s.27-3.14.76-4.59l-7.98-6.19C.92 16.46 0 20.12 0 24c0 3.88.92 7.54 2.56 10.78l7.97-6.19z"
      />
      <path
        fill="#34A853"
        d="M24 48c6.48 0 11.93-2.13 15.89-5.81l-7.73-6c-2.15 1.45-4.92 2.3-8.16 2.3-6.26 0-11.57-4.22-13.47-9.91l-7.98 6.19C6.51 42.62 14.62 48 24 48z"
      />
      <path fill="none" d="M0 0h48v48H0z" />
    </svg>
  );
}

interface GoogleSignInButtonProps {
  /** Đường dẫn quay lại sau khi đăng nhập thành công. */
  callbackUrl?: string;
  label?: string;
  /**
   * Đã điền AUTH_GOOGLE_ID và AUTH_GOOGLE_SECRET chưa. Do server component cha
   * đọc rồi truyền xuống — xem {@link import("@/lib/googleAuthConfig")}.
   * Chưa cấu hình mà vẫn cho bấm thì người dùng bị văng sang trang lỗi
   * "invalid_client" tiếng Anh của Google, không hiểu chuyện gì xảy ra.
   */
  enabled?: boolean;
}

export default function GoogleSignInButton({
  callbackUrl = "/",
  label = "Đăng nhập với Google",
  enabled = true,
}: GoogleSignInButtonProps) {
  const [isRedirecting, setIsRedirecting] = useState(false);

  async function handleClick() {
    setIsRedirecting(true);
    try {
      // Auth.js sẽ tự chuyển hướng sang Google. Nếu backend trả 409
      // (email đã đăng ký bằng mật khẩu), callback signIn trong src/auth.ts
      // đưa người dùng về /login?error=GoogleEmailExists.
      await signIn("google", { callbackUrl });
    } catch {
      setIsRedirecting(false);
    }
  }

  if (!enabled) {
    return (
      <div className="flex items-start gap-2 rounded-lg border border-dashed border-navy-200 bg-navy-50/60 px-4 py-3 text-sm text-navy-600">
        <Info className="mt-0.5 h-4 w-4 shrink-0 text-navy-400" />
        <p>
          Đăng nhập bằng Google chưa được cấu hình. Xem hướng dẫn lấy Client ID trong file{" "}
          <span className="font-medium text-navy-800">README.md</span>.
        </p>
      </div>
    );
  }

  return (
    <Button
      type="button"
      variant="outline"
      size="lg"
      className="w-full border-navy-200 bg-white hover:bg-navy-50"
      onClick={handleClick}
      isLoading={isRedirecting}
    >
      {!isRedirecting && <GoogleLogo />}
      {label}
    </Button>
  );
}
