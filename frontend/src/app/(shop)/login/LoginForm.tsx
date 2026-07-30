"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { signIn } from "next-auth/react";
import { AlertCircle } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import AuthDivider from "@/components/auth/AuthDivider";
import GoogleSignInButton from "@/components/auth/GoogleSignInButton";
import { getAuthErrorMessage } from "@/lib/authErrors";
import { loginSchema, type LoginFormValues } from "@/lib/validations/auth";

export default function LoginForm({ googleEnabled }: { googleEnabled: boolean }) {
  const router = useRouter();
  const searchParams = useSearchParams();
  const callbackUrl = searchParams.get("callbackUrl") || "/";
  const passwordChanged = searchParams.get("passwordChanged") === "1";
  // Lỗi do đăng nhập Google bị chặn (vd trùng email đã đăng ký bằng mật khẩu).
  const providerError = getAuthErrorMessage(searchParams.get("error"));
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

    router.push(callbackUrl);
    router.refresh();
  }

  return (
    <div className="mx-auto flex min-h-[70vh] max-w-md flex-col justify-center px-4 py-12 sm:px-6">
      <h1 className="text-2xl font-bold text-navy-900">Đăng nhập</h1>
      <p className="mt-1 text-sm text-navy-500">Đăng nhập để tiếp tục mua sắm tại Tạp Hóa Xanh.</p>

      {passwordChanged && (
        <p className="mt-4 rounded-md bg-green-50 px-3 py-2 text-sm text-green-700">
          Đổi mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới.
        </p>
      )}

      {providerError && (
        <div className="mt-4 flex items-start gap-2 rounded-md border border-red-200 bg-red-50 px-3 py-2 text-sm text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <p>{providerError}</p>
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
        <FormField
          label="Email"
          type="email"
          autoComplete="email"
          error={errors.email?.message}
          {...register("email")}
        />
        <FormField
          label="Mật khẩu"
          type="password"
          autoComplete="current-password"
          error={errors.password?.message}
          {...register("password")}
        />

        <div className="flex justify-end">
          <Link href="/forgot-password" className="text-sm font-medium text-navy-700 hover:text-navy-900 hover:underline">
            Quên mật khẩu?
          </Link>
        </div>

        {formError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{formError}</p>}

        <Button type="submit" variant="gold" size="lg" className="w-full" isLoading={isSubmitting}>
          Đăng nhập
        </Button>
      </form>

      <AuthDivider />

      <GoogleSignInButton callbackUrl={callbackUrl} enabled={googleEnabled} />

      <p className="mt-6 text-center text-sm text-navy-600">
        Chưa có tài khoản?{" "}
        <Link href="/register" className="font-medium text-navy-900 hover:underline">
          Đăng ký ngay
        </Link>
      </p>
    </div>
  );
}
