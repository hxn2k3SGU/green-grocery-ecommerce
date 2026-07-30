"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { getSession, signIn, signOut } from "next-auth/react";
import { AlertCircle, ArrowLeft, ShieldCheck } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { loginSchema, type LoginFormValues } from "@/lib/validations/auth";
import { isBackOffice } from "@/types";

export default function AdminLoginForm() {
  const router = useRouter();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginFormValues>({ resolver: zodResolver(loginSchema) });

  async function onSubmit(values: LoginFormValues) {
    setFormError(null);

    const result = await signIn("credentials", {
      email: values.email,
      password: values.password,
      redirect: false,
    });

    if (result?.error) {
      setFormError("Email hoặc mật khẩu không đúng");
      return;
    }

    // Đăng nhập đúng chưa đủ — cửa này chỉ dành cho người của cửa hàng.
    // Tài khoản khách hàng đăng nhập được sẽ bị đăng xuất ngay để không
    // vô tình tạo phiên ở khu quản trị.
    const session = await getSession();
    const role = session?.user?.role;
    if (!isBackOffice(role)) {
      await signOut({ redirect: false });
      setFormError("Tài khoản này không có quyền vào khu quản trị.");
      return;
    }

    // Mỗi vai trò có trang chủ riêng: quản lý xem thống kê, nhân viên vào thẳng
    // màn hình bán hàng.
    router.push(role === "MANAGER" ? "/admin/stats" : "/admin/pos");
    router.refresh();
  }

  return (
    <div className="w-full max-w-md">
      <div className="rounded-2xl border border-navy-700 bg-navy-900 p-8 shadow-2xl">
        <div className="mb-6 flex items-center gap-3">
          <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-gold-500">
            <ShieldCheck className="h-6 w-6 text-navy-900" />
          </div>
          <div>
            <p className="text-lg font-bold text-white">
              Tạp Hóa <span className="text-gold-400">Xanh</span>
            </p>
            <p className="text-xs uppercase tracking-wider text-navy-300">Khu quản trị</p>
          </div>
        </div>

        <h1 className="text-xl font-bold text-white">Đăng nhập quản trị</h1>
        <p className="mt-1 text-sm text-navy-300">
          Dành cho nhân viên và quản lý cửa hàng. Hệ thống tự đưa bạn tới đúng khu
          làm việc theo vai trò.
        </p>

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
          <div className="[&_label]:text-navy-200 [&_input]:border-navy-600 [&_input]:bg-navy-800 [&_input]:text-white [&_input]:placeholder:text-navy-400">
            <FormField
              label="Email quản trị"
              type="email"
              autoComplete="email"
              placeholder="admin@taphoa.vn"
              error={errors.email?.message}
              {...register("email")}
            />
          </div>

          <div className="[&_label]:text-navy-200 [&_input]:border-navy-600 [&_input]:bg-navy-800 [&_input]:text-white [&_input]:placeholder:text-navy-400">
            <FormField
              label="Mật khẩu"
              type="password"
              autoComplete="current-password"
              error={errors.password?.message}
              {...register("password")}
            />
          </div>

          {formError && (
            <div className="flex items-start gap-2 rounded-lg border border-red-500/40 bg-red-500/10 px-3 py-2 text-sm text-red-200">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <p>{formError}</p>
            </div>
          )}

          <Button type="submit" variant="gold" size="lg" className="w-full" isLoading={isSubmitting}>
            Đăng nhập
          </Button>
        </form>
      </div>

      <Link
        href="/"
        className="mt-6 flex items-center justify-center gap-2 text-sm text-navy-500 hover:text-navy-800"
      >
        <ArrowLeft className="h-4 w-4" />
        Quay lại trang bán hàng
      </Link>
    </div>
  );
}
