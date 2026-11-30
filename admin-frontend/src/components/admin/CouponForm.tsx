"use client";

import { useRouter } from "next/navigation";
import { useEffect, useRef, useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { useSession } from "next-auth/react";
import { ChevronDown, X } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { createCoupon, updateCoupon, type CouponPayload } from "@/lib/coupons";
import { getAdminProducts } from "@/lib/admin";
import { cn } from "@/lib/utils";
import type { Category, Coupon } from "@/types";

/** Thông tin tối thiểu của một sản phẩm đã chọn — đủ để hiển thị chip và gửi ID. */
export interface SelectedProduct {
  id: number;
  name: string;
}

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
  startsAt: string;
  expiresAt: string;
  isActive: boolean;
}

/**
 * Ô tìm kiếm sản phẩm theo TÊN: gõ để tìm (debounce 300ms), bấm gợi ý để thêm,
 * sản phẩm đã chọn hiện thành chip có nút bỏ. Không cần nhớ ID nữa.
 */
function ProductSearchSelect({
  accessToken,
  selected,
  onChange,
}: {
  accessToken?: string;
  selected: SelectedProduct[];
  onChange: (products: SelectedProduct[]) => void;
}) {
  const [query, setQuery] = useState("");
  const [suggestions, setSuggestions] = useState<SelectedProduct[]>([]);
  const [searching, setSearching] = useState(false);
  const [open, setOpen] = useState(false);
  const wrapRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (!open) return;
    function onClickOutside(e: MouseEvent) {
      if (wrapRef.current && !wrapRef.current.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener("mousedown", onClickOutside);
    return () => document.removeEventListener("mousedown", onClickOutside);
  }, [open]);

  // Debounce: chỉ gọi API sau khi ngừng gõ 300ms.
  useEffect(() => {
    const q = query.trim();
    if (!accessToken || q.length < 2) {
      setSuggestions([]);
      return;
    }
    setSearching(true);
    const timer = setTimeout(async () => {
      try {
        const page = await getAdminProducts(accessToken, q, 0, 8);
        setSuggestions(page.items.map((p) => ({ id: p.id, name: p.name })));
      } catch {
        setSuggestions([]);
      } finally {
        setSearching(false);
      }
    }, 300);
    return () => clearTimeout(timer);
  }, [query, accessToken]);

  function add(product: SelectedProduct) {
    if (!selected.some((p) => p.id === product.id)) onChange([...selected, product]);
    setQuery("");
    setSuggestions([]);
  }

  function remove(id: number) {
    onChange(selected.filter((p) => p.id !== id));
  }

  const visible = suggestions.filter((s) => !selected.some((p) => p.id === s.id));

  return (
    <div ref={wrapRef} className="relative">
      <label className="mb-1.5 block text-sm font-medium text-navy-800">
        Sản phẩm áp dụng — gõ tên để tìm, bỏ trống là không giới hạn theo sản phẩm
      </label>
      <input
        type="text"
        value={query}
        onChange={(e) => {
          setQuery(e.target.value);
          setOpen(true);
        }}
        onFocus={() => setOpen(true)}
        placeholder="VD: nước xả, coca, hạt nêm..."
        className="w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm text-navy-900 placeholder:text-navy-400 focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
      />

      {open && query.trim().length >= 2 && (
        <div className="absolute z-20 mt-1 max-h-56 w-full overflow-y-auto rounded-lg border border-navy-200 bg-white py-1 shadow-lg">
          {searching && <p className="px-3 py-2 text-sm text-navy-500">Đang tìm...</p>}
          {!searching && visible.length === 0 && (
            <p className="px-3 py-2 text-sm text-navy-500">Không tìm thấy sản phẩm phù hợp</p>
          )}
          {!searching &&
            visible.map((s) => (
              <button
                key={s.id}
                type="button"
                onClick={() => add(s)}
                className="block w-full px-3 py-2 text-left text-sm text-navy-800 hover:bg-navy-50"
              >
                {s.name}
              </button>
            ))}
        </div>
      )}

      {selected.length > 0 && (
        <div className="mt-2 flex flex-wrap gap-1.5">
          {selected.map((p) => (
            <span
              key={p.id}
              className="inline-flex items-center gap-1 rounded-full bg-navy-50 px-2.5 py-1 text-xs font-medium text-navy-800"
            >
              {p.name}
              <button
                type="button"
                aria-label={`Bỏ chọn ${p.name}`}
                onClick={() => remove(p.id)}
                className="text-navy-400 hover:text-red-600"
              >
                <X className="h-3 w-3" />
              </button>
            </span>
          ))}
        </div>
      )}
    </div>
  );
}

/** Dropdown đa chọn danh mục: bấm mở danh sách, tick từng danh mục theo TÊN. */
function CategoryMultiSelect({
  categories,
  selected,
  onChange,
}: {
  categories: Category[];
  selected: number[];
  onChange: (ids: number[]) => void;
}) {
  const [open, setOpen] = useState(false);
  const wrapRef = useRef<HTMLDivElement>(null);

  // Bấm ra ngoài thì đóng panel.
  useEffect(() => {
    if (!open) return;
    function onClickOutside(e: MouseEvent) {
      if (wrapRef.current && !wrapRef.current.contains(e.target as Node)) setOpen(false);
    }
    document.addEventListener("mousedown", onClickOutside);
    return () => document.removeEventListener("mousedown", onClickOutside);
  }, [open]);

  function toggle(id: number) {
    onChange(selected.includes(id) ? selected.filter((x) => x !== id) : [...selected, id]);
  }

  const selectedNames = categories.filter((c) => selected.includes(c.id)).map((c) => c.name);

  return (
    <div ref={wrapRef} className="relative">
      <label className="mb-1.5 block text-sm font-medium text-navy-800">
        Danh mục áp dụng — bỏ trống là áp dụng cho mọi sản phẩm
      </label>
      <button
        type="button"
        onClick={() => setOpen((o) => !o)}
        aria-haspopup="listbox"
        aria-expanded={open}
        className="flex w-full items-center justify-between gap-2 rounded-lg border border-navy-200 px-3 py-2.5 text-left text-sm text-navy-900 focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
      >
        <span className={cn("truncate", selectedNames.length === 0 && "text-navy-400")}>
          {selectedNames.length === 0 ? "Tất cả danh mục" : selectedNames.join(", ")}
        </span>
        <ChevronDown className={cn("h-4 w-4 shrink-0 text-navy-500 transition-transform", open && "rotate-180")} />
      </button>

      {open && (
        <div
          role="listbox"
          className="absolute z-20 mt-1 max-h-56 w-full overflow-y-auto rounded-lg border border-navy-200 bg-white py-1 shadow-lg"
        >
          {categories.length === 0 && (
            <p className="px-3 py-2 text-sm text-navy-500">Không tải được danh mục</p>
          )}
          {categories.map((c) => (
            <label
              key={c.id}
              className="flex cursor-pointer items-center gap-2.5 px-3 py-2 text-sm text-navy-800 hover:bg-navy-50"
            >
              <input
                type="checkbox"
                className="h-4 w-4"
                checked={selected.includes(c.id)}
                onChange={() => toggle(c.id)}
              />
              {c.name}
            </label>
          ))}
        </div>
      )}

      {selectedNames.length > 0 && (
        <div className="mt-2 flex flex-wrap gap-1.5">
          {categories
            .filter((c) => selected.includes(c.id))
            .map((c) => (
              <span
                key={c.id}
                className="inline-flex items-center gap-1 rounded-full bg-navy-50 px-2.5 py-1 text-xs font-medium text-navy-800"
              >
                {c.name}
                <button
                  type="button"
                  aria-label={`Bỏ chọn ${c.name}`}
                  onClick={() => toggle(c.id)}
                  className="text-navy-400 hover:text-red-600"
                >
                  <X className="h-3 w-3" />
                </button>
              </span>
            ))}
        </div>
      )}
    </div>
  );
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

export default function CouponForm({
  coupon,
  categories,
  initialProducts = [],
}: {
  coupon?: Coupon;
  categories: Category[];
  initialProducts?: SelectedProduct[];
}) {
  const router = useRouter();
  const { data: session } = useSession();
  const [formError, setFormError] = useState<string | null>(null);
  const [selectedCategoryIds, setSelectedCategoryIds] = useState<number[]>(coupon?.categoryIds ?? []);
  const [selectedProducts, setSelectedProducts] = useState<SelectedProduct[]>(initialProducts);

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
      categoryIds: selectedCategoryIds,
      productIds: selectedProducts.map((p) => p.id),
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
          <CategoryMultiSelect
            categories={categories}
            selected={selectedCategoryIds}
            onChange={setSelectedCategoryIds}
          />
          <ProductSearchSelect
            accessToken={session?.accessToken}
            selected={selectedProducts}
            onChange={setSelectedProducts}
          />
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
