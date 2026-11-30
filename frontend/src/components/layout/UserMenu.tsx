"use client";

import Link from "next/link";
import { useState } from "react";
import { signOut, useSession } from "next-auth/react";
import { LayoutDashboard, LogOut, Package, User, UserCog } from "lucide-react";
import { isBackOffice } from "@/types";
import { adminUrl } from "@/lib/config";

export default function UserMenu() {
  const { data: session, status } = useSession();
  const [open, setOpen] = useState(false);

  if (status === "loading") {
    return <div className="h-6 w-6 animate-pulse rounded-full bg-navy-100" />;
  }

  if (!session) {
    return (
      <Link href="/login" aria-label="Đăng nhập" className="text-navy-700 hover:text-navy-900">
        <User className="h-6 w-6" />
      </Link>
    );
  }

  const backOffice = isBackOffice(session.user.role);

  return (
    <div className="relative">
      <button
        onClick={() => setOpen((o) => !o)}
        className="flex h-8 w-8 items-center justify-center rounded-full bg-navy-900 text-xs font-semibold text-white"
        aria-label="Tài khoản"
      >
        {session.user?.name?.charAt(0).toUpperCase() ?? "U"}
      </button>

      {open && (
        <>
          <div className="fixed inset-0 z-10" onClick={() => setOpen(false)} />
          <div className="absolute right-0 z-20 mt-2 w-56 rounded-lg border border-navy-100 bg-white py-2 shadow-lg">
            <div className="border-b border-navy-100 px-4 py-2">
              <p className="truncate text-sm font-medium text-navy-900">{session.user?.name}</p>
              <p className="truncate text-xs text-navy-500">{session.user?.email}</p>
            </div>

            <Link
              href="/account"
              onClick={() => setOpen(false)}
              className="flex items-center gap-2 px-4 py-2 text-sm text-navy-700 hover:bg-navy-50"
            >
              <UserCog className="h-4 w-4" /> Tài khoản của tôi
            </Link>

            <Link
              href={backOffice ? adminUrl("/admin/orders") : "/orders"}
              onClick={() => setOpen(false)}
              className="flex items-center gap-2 px-4 py-2 text-sm text-navy-700 hover:bg-navy-50"
            >
              <Package className="h-4 w-4" /> {backOffice ? "Quản lý đơn hàng" : "Đơn hàng của tôi"}
            </Link>

            {isBackOffice(session.user.role) && (
              <Link
                href={session.user.role === "MANAGER" ? adminUrl("/admin/stats") : adminUrl("/admin/pos")}
                onClick={() => setOpen(false)}
                className="flex items-center gap-2 px-4 py-2 text-sm text-navy-700 hover:bg-navy-50"
              >
                <LayoutDashboard className="h-4 w-4" />
                {session.user.role === "MANAGER" ? "Trang quản lý" : "Trang bán hàng"}
              </Link>
            )}

            <button
              onClick={() => {
                setOpen(false);
                signOut({ callbackUrl: "/" });
              }}
              className="flex w-full items-center gap-2 px-4 py-2 text-left text-sm text-red-600 hover:bg-red-50"
            >
              <LogOut className="h-4 w-4" /> Đăng xuất
            </button>
          </div>
        </>
      )}
    </div>
  );
}
