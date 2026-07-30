"use client";

import Link from "next/link";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { ArrowLeft, MailCheck } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { requestPasswordReset } from "@/lib/auth-api";
import { forgotPasswordSchema, type ForgotPasswordFormValues } from "@/lib/validations/auth";

export default function ForgotPasswordPage() {
  const [sentToEmail, setSentToEmail] = useState<string | null>(null);
  const [formError, setFormError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<ForgotPasswordFormValues>({ resolver: zodResolver(forgotPasswordSchema) });

  async function onSubmit(values: ForgotPasswordFormValues) {
    setFormError(null);
    try {
      // Backend luôn trả 200 kèm cùng một thông báo, kể cả khi email không tồn tại.
      await requestPasswordReset(values.email);
      setSentToEmail(values.email);
    } catch (error) {
      if (error instanceof ApiError) {
        setFormError(error.message);
      } else {
        setFormError("Không gửi được yêu cầu, vui lòng thử lại sau ít phút.");
      }
    }
  }

  if (sentToEmail) {
    return (
      <div className="mx-auto flex min-h-[70vh] max-w-md flex-col justify-center px-4 py-12 sm:px-6">
        <div className="rounded-xl border border-navy-100 p-6 text-center">
          <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-gold-100">
            <MailCheck className="h-7 w-7 text-gold-600" />
          </div>
          <h1 className="mt-4 text-xl font-bold text-navy-900">Đã gửi yêu cầu</h1>
          <p className="mt-2 text-sm text-navy-600">
            Nếu email tồn tại trong hệ thống, chúng tôi đã gửi mật khẩu tạm tới hộp thư của bạn.
          </p>
          <p className="mt-3 break-all rounded-lg bg-navy-50 px-3 py-2 text-sm font-medium text-navy-800">
            {sentToEmail}
          </p>
          <p className="mt-4 text-sm text-navy-500">
            Vui lòng kiểm tra hộp thư đến — nếu không thấy, hãy xem thêm trong mục{" "}
            <span className="font-semibold text-navy-700">Spam / Thư rác</span>. Mật khẩu tạm{" "}
            <span className="font-semibold text-navy-700">hết hạn sau 15 phút</span>. Sau khi đăng
            nhập bằng mật khẩu tạm, hệ thống sẽ yêu cầu bạn đặt lại mật khẩu mới.
          </p>
          <p className="mt-3 rounded-lg bg-green-50 px-3 py-2 text-sm text-green-700">
            Yên tâm: <span className="font-semibold">mật khẩu cũ của bạn vẫn dùng được bình
            thường</span> cho tới khi bạn tự đặt mật khẩu mới.
          </p>

          <div className="mt-6 space-y-3">
            <Link
              href="/login"
              className="flex w-full items-center justify-center rounded-lg bg-gold-500 px-6 py-3 text-base font-semibold text-navy-900 transition-colors hover:bg-gold-600"
            >
              Quay lại đăng nhập
            </Link>
            <button
              type="button"
              onClick={() => setSentToEmail(null)}
              className="text-sm font-medium text-navy-600 hover:text-navy-900 hover:underline"
            >
              Gửi lại với email khác
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="mx-auto flex min-h-[70vh] max-w-md flex-col justify-center px-4 py-12 sm:px-6">
      <h1 className="text-2xl font-bold text-navy-900">Quên mật khẩu</h1>
      <p className="mt-1 text-sm text-navy-500">
        Nhập email bạn đã dùng để đăng ký. Chúng tôi sẽ gửi một mật khẩu tạm tới hộp thư của bạn.
      </p>

      <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
        <FormField
          label="Email"
          type="email"
          autoComplete="email"
          placeholder="ban@example.com"
          error={errors.email?.message}
          {...register("email")}
        />

        {formError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{formError}</p>}

        <Button type="submit" variant="gold" size="lg" className="w-full" isLoading={isSubmitting}>
          Gửi mật khẩu tạm
        </Button>
      </form>

      <p className="mt-6 text-center text-sm text-navy-600">
        <Link href="/login" className="inline-flex items-center gap-1 font-medium text-navy-900 hover:underline">
          <ArrowLeft className="h-4 w-4" /> Quay lại đăng nhập
        </Link>
      </p>
    </div>
  );
}
