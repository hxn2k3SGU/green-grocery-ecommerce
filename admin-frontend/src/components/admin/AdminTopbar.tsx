"use client";

import { signOut, useSession } from "next-auth/react";
import { LogOut } from "lucide-react";

export default function AdminTopbar() {
  const { data: session } = useSession();

  return (
    <header className="flex items-center justify-between border-b border-navy-100 bg-white px-6 py-4">
      <p className="text-sm text-navy-500">Xin chào, {session?.user?.name}</p>
      <button
        // Đăng xuất khỏi khu quản trị thì quay về cửa đăng nhập quản trị,
        // không đẩy sang trang bán hàng của khách.
        onClick={() => signOut({ callbackUrl: "/admin/login" })}
        className="flex items-center gap-2 text-sm font-medium text-navy-600 hover:text-red-600"
      >
        <LogOut className="h-4 w-4" /> Đăng xuất
      </button>
    </header>
  );
}
