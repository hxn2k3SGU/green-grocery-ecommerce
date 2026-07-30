"use client";

import { signOut } from "next-auth/react";
import { LogOut } from "lucide-react";
import { cn } from "@/lib/utils";

interface SignOutLinkProps {
  label?: string;
  /**
   * "link"   : chữ gạch chân, dùng xen trong câu.
   * "button" : nút viền rõ ràng, chiếm hết chiều ngang — dùng ở /change-password
   *            để lối thoát luôn NHÌN THẤY ĐƯỢC chứ không nằm lẫn trong chữ.
   */
  variant?: "link" | "button";
  className?: string;
}

/**
 * Lối thoát khỏi trang buộc đổi mật khẩu.
 * Sau khi đăng xuất, cookie phiên bị xoá nên proxy.ts không còn đẩy về
 * /change-password nữa — đây là cách chắc chắn nhất để gỡ một cờ
 * mustChangePassword bị kẹt trong JWT, tránh vòng lặp chuyển hướng.
 */
export default function SignOutLink({
  label = "Đăng xuất",
  variant = "link",
  className,
}: SignOutLinkProps) {
  const isButton = variant === "button";

  return (
    <button
      type="button"
      onClick={() => signOut({ callbackUrl: "/login" })}
      className={cn(
        isButton
          ? "inline-flex w-full items-center justify-center gap-2 rounded-lg border border-navy-200 px-4 py-2.5 text-sm font-medium text-navy-700 transition-colors hover:bg-navy-50"
          : "font-medium text-navy-800 hover:underline",
        className
      )}
    >
      {isButton && <LogOut className="h-4 w-4" aria-hidden="true" />}
      {label}
    </button>
  );
}
