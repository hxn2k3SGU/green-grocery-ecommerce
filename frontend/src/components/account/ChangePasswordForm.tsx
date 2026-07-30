"use client";

import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { signOut, useSession } from "next-auth/react";
import { ShieldCheck } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { changeMyPassword } from "@/lib/users";
import { changePasswordSchema, type ChangePasswordFormValues } from "@/lib/validations/account";

interface ChangePasswordFormProps {
  /** Ở luồng buộc đổi mật khẩu, "mật khẩu hiện tại" chính là mật khẩu tạm gửi qua email. */
  currentPasswordLabel?: string;
  submitLabel?: string;
  /** Ghi chú nhỏ phía trên nút bấm. */
  hint?: string;
  /** Nút bấm chiếm hết chiều ngang (dùng cho trang /change-password). */
  fullWidthSubmit?: boolean;
}

export default function ChangePasswordForm({
  currentPasswordLabel = "Mật khẩu hiện tại",
  submitLabel = "Đổi mật khẩu",
  hint = "Sau khi đổi mật khẩu, bạn sẽ được đăng xuất và cần đăng nhập lại.",
  fullWidthSubmit = false,
}: ChangePasswordFormProps = {}) {
  const { data: session } = useSession();
  const [formError, setFormError] = useState<string | null>(null);
  const [succeeded, setSucceeded] = useState(false);
  /** Mật khẩu đã đổi xong nhưng signOut() không chạy được (mất mạng...). */
  const [signOutFailed, setSignOutFailed] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<ChangePasswordFormValues>({ resolver: zodResolver(changePasswordSchema) });

  async function onSubmit(values: ChangePasswordFormValues) {
    setFormError(null);

    if (!session?.accessToken) {
      setFormError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
      return;
    }

    try {
      await changeMyPassword(
        { currentPassword: values.currentPassword, newPassword: values.newPassword },
        session.accessToken
      );
    } catch (error) {
      if (error instanceof ApiError) {
        setFormError(error.message);
      } else {
        setFormError("Không đổi được mật khẩu, vui lòng thử lại");
      }
      return;
    }

    // Từ đây trở đi mật khẩu ĐÃ đổi thành công ở backend, cờ mustChangePassword
    // đã tắt — nhưng JWT trong cookie của NextAuth vẫn mang giá trị cũ (true).
    // Nếu giữ nguyên phiên thì proxy.ts sẽ đẩy mọi trang về /change-password.
    //
    // KHÔNG dùng setTimeout ở đây: mọi khoảng chờ đều là một cửa sổ mà người dùng
    // có thể đóng tab / bấm Back / mất mạng, khiến signOut() không bao giờ chạy và
    // cookie kẹt cờ cũ. Gọi signOut() ngay lập tức để cửa sổ đó bằng không.
    setSucceeded(true);
    try {
      await signOut({ callbackUrl: "/login?passwordChanged=1" });
    } catch {
      // Rất hiếm (mất mạng đúng lúc). Hiện nút để người dùng tự thoát,
      // và proxy.ts vẫn cho /login đi qua nên họ không bị nhốt.
      setSignOutFailed(true);
    }
  }

  if (succeeded) {
    return (
      <div className="space-y-3">
        <div className="flex items-start gap-3 rounded-lg bg-green-50 px-4 py-3 text-sm text-green-700">
          <ShieldCheck className="h-5 w-5 shrink-0" />
          <p>
            Đổi mật khẩu thành công. Đang đưa bạn ra trang đăng nhập để vào lại bằng mật khẩu mới...
          </p>
        </div>

        {signOutFailed && (
          <div className="space-y-2 rounded-lg bg-amber-50 px-4 py-3 text-sm text-amber-800">
            <p>
              Mật khẩu mới đã được lưu, nhưng chưa đăng xuất được phiên cũ. Hãy bấm nút bên dưới để
              đăng xuất và đăng nhập lại bằng mật khẩu mới.
            </p>
            <Button
              type="button"
              variant="primary"
              size="md"
              onClick={() => signOut({ callbackUrl: "/login?passwordChanged=1" })}
            >
              Đăng xuất ngay
            </Button>
          </div>
        )}
      </div>
    );
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
      <FormField
        label={currentPasswordLabel}
        type="password"
        autoComplete="current-password"
        error={errors.currentPassword?.message}
        {...register("currentPassword")}
      />
      <FormField
        label="Mật khẩu mới"
        type="password"
        autoComplete="new-password"
        error={errors.newPassword?.message}
        {...register("newPassword")}
      />
      <FormField
        label="Xác nhận mật khẩu mới"
        type="password"
        autoComplete="new-password"
        error={errors.confirmPassword?.message}
        {...register("confirmPassword")}
      />

      {formError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{formError}</p>}

      <p className="text-xs text-navy-400">{hint}</p>

      <Button
        type="submit"
        variant="primary"
        size={fullWidthSubmit ? "lg" : "md"}
        className={fullWidthSubmit ? "w-full" : undefined}
        isLoading={isSubmitting}
      >
        {submitLabel}
      </Button>
    </form>
  );
}
