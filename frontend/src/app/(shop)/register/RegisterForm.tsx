"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { signIn } from "next-auth/react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import AuthDivider from "@/components/auth/AuthDivider";
import GoogleSignInButton from "@/components/auth/GoogleSignInButton";
import { apiFetch, ApiError } from "@/lib/api";
import { registerSchema, type RegisterFormValues } from "@/lib/validations/auth";
import type { AuthResponse } from "@/types";

export default function RegisterForm({ googleEnabled }: { googleEnabled: boolean }) {
  const router = useRouter();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<RegisterFormValues>({ resolver: zodResolver(registerSchema) });

  async function onSubmit(values: RegisterFormValues) {
    setFormError(null);
    try {
      await apiFetch<AuthResponse>("/auth/register", {
        method: "POST",
        body: JSON.stringify({
          fullName: values.fullName,
          email: values.email,
          phone: values.phone || undefined,
          password: values.password,
        }),
      });

      const result = await signIn("credentials", {
        email: values.email,
        password: values.password,
        redirect: false,
      });

      if (result?.error) {
        setFormError("Tạo tài khoản thành công, vui lòng đăng nhập.");
        router.push("/login");
        return;
      }

      router.push("/");
      router.refresh();
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.fieldErrors) {
          for (const [field, message] of Object.entries(error.fieldErrors)) {
            setError(field as keyof RegisterFormValues, { message });
          }
        }
        setFormError(error.message);
      } else {
        setFormError("Đã có lỗi xảy ra, vui lòng thử lại");
      }
    }
  }

  return (
    <div className="mx-auto flex min-h-[70vh] max-w-md flex-col justify-center px-4 py-12 sm:px-6">
      <h1 className="text-2xl font-bold text-navy-900">Tạo tài khoản</h1>
      <p className="mt-1 text-sm text-navy-500">Đăng ký để mua sắm và theo dõi đơn hàng dễ dàng hơn.</p>

      <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
        <FormField label="Họ và tên" error={errors.fullName?.message} {...register("fullName")} />
        <FormField label="Email" type="email" autoComplete="email" error={errors.email?.message} {...register("email")} />
        <FormField label="Số điện thoại (không bắt buộc)" type="tel" error={errors.phone?.message} {...register("phone")} />
        <FormField
          label="Mật khẩu"
          type="password"
          autoComplete="new-password"
          error={errors.password?.message}
          {...register("password")}
        />
        <FormField
          label="Xác nhận mật khẩu"
          type="password"
          autoComplete="new-password"
          error={errors.confirmPassword?.message}
          {...register("confirmPassword")}
        />

        {formError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{formError}</p>}

        <Button type="submit" variant="gold" size="lg" className="w-full" isLoading={isSubmitting}>
          Đăng ký
        </Button>
      </form>

      <AuthDivider />

      <GoogleSignInButton callbackUrl="/" label="Đăng ký với Google" enabled={googleEnabled} />

      <p className="mt-6 text-center text-sm text-navy-600">
        Đã có tài khoản?{" "}
        <Link href="/login" className="font-medium text-navy-900 hover:underline">
          Đăng nhập
        </Link>
      </p>
    </div>
  );
}
