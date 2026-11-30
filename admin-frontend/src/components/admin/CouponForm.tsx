"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { useSession } from "next-auth/react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { createCoupon, updateCoupon, type CouponPayload } from "@/lib/coupons";
import type { Coupon } from "@/types";

interface CouponFormValues {
  code: string;
  description: string;
  discountType: "PERCENT" | "FIXED";
  discountValue: string;
  maxDiscountAmount: string;
  minOrderAmount: string;
  usageLimit: string;
  perCustomerLimit: string;
  firstOrderOnly: boolean;
  categoryIds: string;
  productIds: string;
  startsAt: string;
  expiresAt: string;
  isActive: boolean;
}

/** ISO 8601 -> chuỗi cho input[type=datetime-local] theo giờ máy người dùng. */
function toLocalInput(iso: string | null): string {
  if (!iso) return "";
  const d = new Date(iso);
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

/** Ngược lại: chuỗi datetime-local -> ISO có múi giờ, để máy chủ hiểu đúng thời điểm. */
function toIso(local: string): string | null {
  return local ? new Date(local).toISOString() : null;
}

export default function CouponForm({ coupon }: { coupon?: Coupon }) {
  const router = useRouter();
  const { data: session } = useSession();
  const [formError, setFormError] = useState<string | null>(null);

  const {
    control,
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<CouponFormValues>({
    defaultValues: {
      code: coupon?.code ?? "",
      description: coupon?.description ?? "",
      discountType: coupon?.discountType ?? "PERCENT",
      discountValue: coupon ? String(coupon.discountValue) : "",
      maxDiscountAmount: coupon?.maxDiscountAmount != null ? String(coupon.maxDiscountAmount) : "",
      minOrderAmount: coupon ? String(coupon.minOrderAmount) : "0",
      usageLimit: coupon?.usageLimit != null ? String(coupon.usageLimit) : "",
      perCustomerLimit: coupon?.perCustomerLimit != null ? String(coupon.perCustomerLimit) : "",
      firstOrderOnly: coupon?.firstOrderOnly ?? false,
      categoryIds: coupon?.categoryIds.join(", ") ?? "",
      productIds: coupon?.productIds.join(", ") ?? "",
      startsAt: toLocalInput(coupon?.startsAt ?? null),
      expiresAt: toLocalInput(coupon?.expiresAt ?? null),
      isActive: coupon?.isActive ?? true,
    },
  });

  const discountType = useWatch({ control, name: "discountType" });

  async function onSubmit(values: CouponFormValues) {
    setFormError(null);
    if (!session?.accessToken) {
      setFormError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
      return;
    }

    const payload: CouponPayload = {
      code: values.code.trim().toUpperCase(),
      description: values.description.trim() || undefined,
      discountType: values.discountType,
      discountValue: Number(values.discountValue),
      // Trần giảm chỉ có nghĩa với loại phần trăm.
      maxDiscountAmount:
        values.discountType === "PERCENT" && values.maxDiscountAmount
          ? Number(values.maxDiscountAmount)
          : null,
      minOrderAmount: values.minOrderAmount ? Number(values.minOrderAmount) : 0,
      usageLimit: values.usageLimit ? Number(values.usageLimit) : null,
      perCustomerLimit: values.perCustomerLimit ? Number(values.perCustomerLimit) : null,
      firstOrderOnly: values.firstOrderOnly,
      categoryIds: values.categoryIds.split(",").map(Number).filter(Number.isInteger),
      productIds: values.productIds.split(",").map(Number).filter(Number.isInteger),
      startsAt: toIso(values.startsAt),
      expiresAt: toIso(values.expiresAt),
      isActive: values.isActive,
    };

    try {
      if (coupon) {
        await updateCoupon(coupon.id, payload, session.accessToken);
      } else {
        await createCoupon(payload, session.accessToken);
      }
      router.push("/admin/coupons");
      router.refresh();
    } catch (e) {
      setFormError(e instanceof ApiError ? e.message : "Lưu thất bại, vui lòng thử lại");
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="max-w-2xl space-y-5">
      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-navy-900">Thông tin mã</h2>
        <div className="space-y-4">
          <FormField
            label="Mã khuyến mãi"
            placeholder="VD: SALE50"
            className="font-mono uppercase"
            error={errors.code?.message}
            {...register("code", {
              required: "Vui lòng nhập mã",
              pattern: {
                value: /^[A-Za-z0-9_-]+$/,
                message: "Chỉ gồm chữ, số, gạch ngang, gạch dưới — không dấu, không khoảng trắng",
              },
              minLength: { value: 3, message: "Mã phải từ 3 ký tự" },
            })}
          />
          <FormField
            label="Mô tả (hiển thị cho khách khi áp mã)"
            placeholder="VD: Giảm 10% cho khách mới"
            error={errors.description?.message}
            {...register("description")}
          />
        </div>
      </div>

      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-navy-900">Mức giảm</h2>
        <div className="space-y-4">
          <div>
            <label className="mb-1.5 block text-sm font-medium text-navy-800">Hình thức</label>
            <select
              className="w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm text-navy-900 focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
              {...register("discountType")}
            >
              <option value="PERCENT">Giảm theo phần trăm (%)</option>
              <option value="FIXED">Giảm số tiền cố định (đ)</option>
            </select>
          </div>

          <FormField
            label={discountType === "PERCENT" ? "Phần trăm giảm (%)" : "Số tiền giảm (đ)"}
            type="number"
            min={0}
            step={discountType === "PERCENT" ? 1 : 1000}
            error={errors.discountValue?.message}
            {...register("discountValue", {
              required: "Vui lòng nhập mức giảm",
              validate: (v) => {
                const n = Number(v);
                if (!(n > 0)) return "Mức giảm phải lớn hơn 0";
                if (discountType === "PERCENT" && n > 100) return "Phần trăm không thể vượt quá 100";
                return true;
              },
            })}
          />

          {discountType === "PERCENT" && (
            <FormField
              label="Giảm tối đa (đ) — để trống nếu không giới hạn"
              type="number"
              min={0}
              step={1000}
              placeholder="VD: 50000"
              error={errors.maxDiscountAmount?.message}
              {...register("maxDiscountAmount")}
            />
          )}

          <FormField
            label="Giá trị đơn tối thiểu (đ)"
            type="number"
            min={0}
            step={1000}
            error={errors.minOrderAmount?.message}
            {...register("minOrderAmount")}
          />
        </div>
      </div>

      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-navy-900">Giới hạn áp dụng</h2>
        <div className="space-y-4">
          <FormField
            label="Số lượt dùng tối đa — để trống nếu không giới hạn"
            type="number"
            min={1}
            placeholder="VD: 100"
            error={errors.usageLimit?.message}
            {...register("usageLimit")}
          />
          <FormField
            label="Số lượt tối đa cho mỗi khách — để trống nếu không giới hạn"
            type="number"
            min={1}
            placeholder="VD: 1"
            error={errors.perCustomerLimit?.message}
            {...register("perCustomerLimit")}
          />
          <label className="flex cursor-pointer items-center gap-2">
            <input type="checkbox" className="h-4 w-4" {...register("firstOrderOnly")} />
            <span className="text-sm text-navy-800">Chỉ áp dụng cho đơn hàng đầu tiên</span>
          </label>
          <FormField label="ID danh mục áp dụng — phân cách bằng dấu phẩy" placeholder="VD: 1, 3"
            error={errors.categoryIds?.message} {...register("categoryIds")} />
          <FormField label="ID sản phẩm áp dụng — phân cách bằng dấu phẩy" placeholder="VD: 12, 15"
            error={errors.productIds?.message} {...register("productIds")} />
          {coupon && (
            <p className="text-xs text-navy-500">
              Đã dùng: <span className="font-semibold text-navy-800">{coupon.usedCount}</span> lượt
            </p>
          )}

          <div className="grid gap-4 sm:grid-cols-2">
            <FormField
              label="Bắt đầu từ (không bắt buộc)"
              type="datetime-local"
              error={errors.startsAt?.message}
              {...register("startsAt")}
            />
            <FormField
              label="Hết hạn lúc (không bắt buộc)"
              type="datetime-local"
              error={errors.expiresAt?.message}
              {...register("expiresAt")}
            />
          </div>

          <label className="flex cursor-pointer items-center gap-2">
            <input type="checkbox" className="h-4 w-4" {...register("isActive")} />
            <span className="text-sm text-navy-800">Đang áp dụng</span>
          </label>
        </div>
      </div>

      {formError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{formError}</p>}

      <div className="flex gap-3">
        <Button type="submit" variant="gold" size="lg" isLoading={isSubmitting}>
          {coupon ? "Lưu thay đổi" : "Tạo mã"}
        </Button>
        <Button type="button" variant="outline" size="lg" onClick={() => router.back()}>
          Hủy
        </Button>
      </div>
    </form>
  );
}
