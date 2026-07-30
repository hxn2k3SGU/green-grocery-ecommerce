"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import { useSession } from "next-auth/react";
import { CheckCircle2 } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { updateMyProfile } from "@/lib/users";
import { updateProfileSchema, type UpdateProfileFormValues } from "@/lib/validations/account";
import type { UserProfile } from "@/types";

export default function ProfileForm({ profile }: { profile: UserProfile }) {
  const router = useRouter();
  const { data: session, update } = useSession();
  const [formError, setFormError] = useState<string | null>(null);
  const [saved, setSaved] = useState(false);

  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting, isDirty },
  } = useForm<UpdateProfileFormValues>({
    resolver: zodResolver(updateProfileSchema),
    defaultValues: {
      fullName: profile.fullName,
      phone: profile.phone ?? "",
    },
  });

  async function onSubmit(values: UpdateProfileFormValues) {
    setFormError(null);
    setSaved(false);

    if (!session?.accessToken) {
      setFormError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
      return;
    }

    try {
      const updated = await updateMyProfile(
        { fullName: values.fullName, phone: values.phone },
        session.accessToken
      );

      // Đồng bộ tên mới vào session để header hiển thị đúng ngay lập tức.
      await update({ name: updated.fullName });

      reset({ fullName: updated.fullName, phone: updated.phone ?? "" });
      setSaved(true);
      router.refresh();
    } catch (error) {
      if (error instanceof ApiError) {
        if (error.fieldErrors) {
          for (const [field, message] of Object.entries(error.fieldErrors)) {
            setError(field as keyof UpdateProfileFormValues, { message });
          }
        }
        setFormError(error.message);
      } else {
        setFormError("Không lưu được thay đổi, vui lòng thử lại");
      }
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
      <FormField label="Họ và tên" error={errors.fullName?.message} {...register("fullName")} />

      <FormField
        label="Số điện thoại"
        type="tel"
        placeholder="Chưa cập nhật"
        error={errors.phone?.message}
        {...register("phone")}
      />

      <div>
        <label className="mb-1.5 block text-sm font-medium text-navy-800">Email</label>
        <input
          value={profile.email}
          disabled
          readOnly
          className="w-full cursor-not-allowed rounded-lg border border-navy-100 bg-navy-50 px-3 py-2.5 text-sm text-navy-500"
        />
        <p className="mt-1 text-xs text-navy-400">Email đăng nhập không thể thay đổi.</p>
      </div>

      {formError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{formError}</p>}

      {saved && (
        <p className="flex items-center gap-2 rounded-md bg-green-50 px-3 py-2 text-sm text-green-700">
          <CheckCircle2 className="h-4 w-4" /> Đã lưu thông tin tài khoản.
        </p>
      )}

      <Button type="submit" variant="primary" isLoading={isSubmitting} disabled={!isDirty}>
        Lưu thay đổi
      </Button>
    </form>
  );
}
