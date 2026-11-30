import type { Metadata } from "next";
import Link from "next/link";
import { CalendarDays, Package, Wallet } from "lucide-react";
import { auth } from "@/auth";
import { getMyProfile } from "@/lib/users";
import { formatCurrency, formatDateOnly } from "@/lib/utils";
import ProfileForm from "@/components/account/ProfileForm";
import ChangePasswordForm from "@/components/account/ChangePasswordForm";
import { getNotifications, getSessions } from "@/lib/security";
import { SecurityAndNotifications } from "@/components/account/SecurityAndNotifications";
import { adminUrl } from "@/lib/config";

export const metadata: Metadata = { title: "Tài khoản của tôi" };

export default async function AccountPage() {
  const session = await auth();
  if (!session?.accessToken) {
    // proxy.ts đã chặn khách chưa đăng nhập trước khi tới đây.
    return null;
  }

  const [profile, sessions, notifications] = await Promise.all([
    getMyProfile(session.accessToken), getSessions(session.accessToken), getNotifications(session.accessToken),
  ]);

  return (
    <div className="mx-auto max-w-4xl px-4 py-6 sm:px-6 lg:px-8">
      <h1 className="text-xl font-bold text-navy-900">Tài khoản của tôi</h1>
      <p className="mt-1 text-sm text-navy-500">
        Xem và cập nhật thông tin cá nhân, đổi mật khẩu đăng nhập.
      </p>

      {/* Thẻ tổng quan tài khoản */}
      <section className="mt-6 rounded-xl border border-navy-100 bg-navy-900 p-5 text-white sm:p-6">
        <div className="flex items-center gap-4">
          <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-full bg-gold-500 text-xl font-bold text-navy-900">
            {profile.fullName.charAt(0).toUpperCase()}
          </div>
          <div className="min-w-0">
            <p className="truncate text-lg font-semibold">{profile.fullName}</p>
            <p className="truncate text-sm text-navy-200">{profile.email}</p>
          </div>
          {profile.role !== "CUSTOMER" && (
            <span className="ml-auto shrink-0 rounded-full bg-gold-500 px-3 py-1 text-xs font-bold text-navy-900">
              {profile.role === "MANAGER" ? "Quản lý" : "Nhân viên"}
            </span>
          )}
        </div>

        <dl className="mt-5 grid grid-cols-1 gap-4 border-t border-navy-700 pt-5 sm:grid-cols-3">
          <div className="flex items-center gap-3">
            <CalendarDays className="h-5 w-5 shrink-0 text-gold-400" />
            <div>
              <dt className="text-xs text-navy-300">Ngày tham gia</dt>
              <dd className="text-sm font-semibold">{formatDateOnly(profile.createdAt)}</dd>
            </div>
          </div>
          <div className="flex items-center gap-3">
            <Package className="h-5 w-5 shrink-0 text-gold-400" />
            <div>
              <dt className="text-xs text-navy-300">Tổng số đơn hàng</dt>
              <dd className="text-sm font-semibold">{profile.totalOrders} đơn</dd>
            </div>
          </div>
          <div className="flex items-center gap-3">
            <Wallet className="h-5 w-5 shrink-0 text-gold-400" />
            <div>
              <dt className="text-xs text-navy-300">Tổng chi tiêu</dt>
              <dd className="text-sm font-semibold">{formatCurrency(profile.totalSpent)}</dd>
            </div>
          </div>
        </dl>

        <Link
          href={profile.role === "CUSTOMER" ? "/orders" : adminUrl("/admin/orders")}
          className="mt-5 inline-block text-sm font-medium text-gold-400 hover:text-gold-300"
        >
          {profile.role === "CUSTOMER" ? "Xem lịch sử đơn hàng" : "Quản lý đơn hàng"} &rarr;
        </Link>
      </section>

      <div className="mt-6 grid gap-6 lg:grid-cols-2">
        <section className="rounded-xl border border-navy-100 p-5 sm:p-6">
          <h2 className="mb-1 text-base font-semibold text-navy-900">Thông tin cá nhân</h2>
          <p className="mb-5 text-sm text-navy-500">
            Xem và cập nhật tên, số điện thoại của tài khoản.
          </p>
          <ProfileForm profile={profile} />
        </section>

        <section className="rounded-xl border border-navy-100 p-5 sm:p-6">
          <h2 className="mb-1 text-base font-semibold text-navy-900">Đổi mật khẩu</h2>
          {profile.provider === "GOOGLE" ? (
            <p className="rounded-lg bg-navy-50 px-3 py-3 text-sm text-navy-700">
              Tài khoản của bạn đăng nhập bằng Google nên không có mật khẩu để đổi. Hãy tiếp tục
              dùng nút &ldquo;Đăng nhập với Google&rdquo; ở trang đăng nhập.
            </p>
          ) : (
            <>
              <p className="mb-5 text-sm text-navy-500">
                Dùng mật khẩu từ 6 ký tự trở lên để bảo vệ tài khoản.
              </p>
              <ChangePasswordForm />
            </>
          )}
        </section>
      </div>
      <SecurityAndNotifications token={session.accessToken} sessions={sessions} notifications={notifications.items} />
    </div>
  );
}
