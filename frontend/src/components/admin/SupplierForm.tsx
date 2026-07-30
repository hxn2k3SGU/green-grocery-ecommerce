"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { useSession } from "next-auth/react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { createSupplier, updateSupplier, type SupplierPayload } from "@/lib/backoffice";
import type { Supplier } from "@/types";

interface SupplierFormValues {
  name: string;
  contactPerson: string;
  phone: string;
  email: string;
  address: string;
  taxCode: string;
  note: string;
  isActive: boolean;
}

export default function SupplierForm({ supplier }: { supplier?: Supplier }) {
  const router = useRouter();
  const { data: session } = useSession();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<SupplierFormValues>({
    defaultValues: {
      name: supplier?.name ?? "",
      contactPerson: supplier?.contactPerson ?? "",
      phone: supplier?.phone ?? "",
      email: supplier?.email ?? "",
      address: supplier?.address ?? "",
      taxCode: supplier?.taxCode ?? "",
      note: supplier?.note ?? "",
      isActive: supplier?.isActive ?? true,
    },
  });

  async function onSubmit(values: SupplierFormValues) {
    setFormError(null);
    if (!session?.accessToken) {
      setFormError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
      return;
    }

    const payload: SupplierPayload = {
      name: values.name.trim(),
      contactPerson: values.contactPerson.trim() || undefined,
      phone: values.phone.trim() || undefined,
      email: values.email.trim() || undefined,
      address: values.address.trim() || undefined,
      taxCode: values.taxCode.trim() || undefined,
      note: values.note.trim() || undefined,
      isActive: values.isActive,
    };

    try {
      if (supplier) {
        await updateSupplier(supplier.id, payload, session.accessToken);
      } else {
        await createSupplier(payload, session.accessToken);
      }
      router.push("/admin/suppliers");
      router.refresh();
    } catch (e) {
      setFormError(e instanceof ApiError ? e.message : "Lưu thất bại, vui lòng thử lại");
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="max-w-2xl space-y-5">
      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-navy-900">Thông tin nhà cung cấp</h2>
        <div className="space-y-4">
          <FormField
            label="Tên nhà cung cấp"
            placeholder="VD: Công ty TNHH Thực phẩm Sài Gòn"
            error={errors.name?.message}
            {...register("name", {
              required: "Vui lòng nhập tên nhà cung cấp",
              maxLength: { value: 200, message: "Tối đa 200 ký tự" },
            })}
          />

          <div className="grid gap-4 sm:grid-cols-2">
            <FormField
              label="Người liên hệ"
              placeholder="VD: Nguyễn Văn Bình"
              error={errors.contactPerson?.message}
              {...register("contactPerson")}
            />
            <FormField
              label="Số điện thoại"
              placeholder="0903111222"
              inputMode="tel"
              error={errors.phone?.message}
              {...register("phone", {
                pattern: {
                  value: /^$|^0\d{9,10}$/,
                  message: "Số điện thoại phải gồm 10-11 số và bắt đầu bằng 0",
                },
              })}
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <FormField
              label="Email"
              type="email"
              placeholder="kinhdoanh@nhacungcap.vn"
              error={errors.email?.message}
              {...register("email")}
            />
            <FormField
              label="Mã số thuế"
              placeholder="0301234567"
              error={errors.taxCode?.message}
              {...register("taxCode")}
            />
          </div>

          <FormField
            label="Địa chỉ"
            placeholder="15 Nguyễn Văn Linh, Quận 7, TP.HCM"
            error={errors.address?.message}
            {...register("address")}
          />

          <div>
            <label htmlFor="note" className="mb-1.5 block text-sm font-medium text-navy-800">
              Ghi chú
            </label>
            <textarea
              id="note"
              rows={3}
              placeholder="Mặt hàng cung cấp, lịch giao hàng, điều khoản thanh toán..."
              className="w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm text-navy-900 placeholder:text-navy-400 focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
              {...register("note")}
            />
          </div>

          <label className="flex items-start gap-2.5">
            <input type="checkbox" className="mt-0.5 h-4 w-4" {...register("isActive")} />
            <span className="text-sm">
              <span className="font-medium text-navy-800">Đang hợp tác</span>
              <span className="block text-xs text-navy-500">
                Chỉ nhà cung cấp đang hợp tác mới hiện ra khi lập phiếu nhập hàng.
              </span>
            </span>
          </label>
        </div>
      </div>

      {formError && (
        <div className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{formError}</div>
      )}

      <div className="flex gap-3">
        <Button type="submit" variant="gold" isLoading={isSubmitting}>
          {supplier ? "Lưu thay đổi" : "Thêm nhà cung cấp"}
        </Button>
        <Button type="button" variant="outline" onClick={() => router.back()}>
          Huỷ
        </Button>
      </div>
    </form>
  );
}
