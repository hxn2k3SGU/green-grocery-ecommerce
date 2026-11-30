"use client";

import { useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { useSession } from "next-auth/react";
import { useForm, useWatch } from "react-hook-form";
import { zodResolver } from "@hookform/resolvers/zod";
import Image from "next/image";
import { Banknote, Landmark, Minus, Plus, Trash2 } from "lucide-react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import CouponInput from "@/components/checkout/CouponInput";
import { ApiError } from "@/lib/api";
import { isBackOffice, type ValidatedCoupon } from "@/types";
import { createOrder } from "@/lib/orders";
import { adminUrl } from "@/lib/config";
import { createVnpayPaymentUrl } from "@/lib/payments";
import { cartTotalPrice, useCartStore } from "@/store/cartStore";
import { useHasMounted } from "@/hooks/useHasMounted";
import { checkoutSchema, type CheckoutFormValues } from "@/lib/validations/checkout";
import { cn, formatCurrency } from "@/lib/utils";

const FREE_SHIPPING_THRESHOLD = 300_000;
const STANDARD_SHIPPING_FEE = 20_000;

export default function CheckoutPage() {
  const router = useRouter();
  const { data: session } = useSession();
  const mounted = useHasMounted();
  const items = useCartStore((state) => state.items);
  const clearCart = useCartStore((state) => state.clear);
  const updateQuantity = useCartStore((state) => state.updateQuantity);
  const removeItem = useCartStore((state) => state.removeItem);
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [orderPlaced, setOrderPlaced] = useState(false);
  const [coupon, setCoupon] = useState<ValidatedCoupon | null>(null);

  const {
    control,
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<CheckoutFormValues>({
    resolver: zodResolver(checkoutSchema),
    defaultValues: { paymentMethod: "COD", shippingName: "" },
  });

  useEffect(() => {
    if (session?.user?.name) {
      setValue("shippingName", session.user.name);
    }
  }, [session?.user?.name, setValue]);

  useEffect(() => {
    if (mounted && items.length === 0 && !orderPlaced) {
      router.replace("/cart");
    }
  }, [mounted, items.length, orderPlaced, router]);

  const paymentMethod = useWatch({ control, name: "paymentMethod" });

  /**
   * Đổi giỏ hàng thì mã khuyến mãi đã áp không còn đúng nữa (số tiền giảm được
   * máy chủ tính theo giỏ cũ) — hủy để khách bấm Áp dụng lại với giỏ mới.
   */
  function changeQuantity(productId: number, next: number) {
    updateQuantity(productId, next);
    if (coupon) setCoupon(null);
  }

  function handleRemoveItem(productId: number) {
    removeItem(productId);
    if (coupon) setCoupon(null);
  }

  async function onSubmit(values: CheckoutFormValues) {
    if (isBackOffice(session?.user.role)) {
      setSubmitError("Tài khoản nội bộ không được phép đặt hàng online.");
      window.location.assign(adminUrl(session?.user.role === "MANAGER" ? "/admin/stats" : "/admin/pos"));
      return;
    }
    if (!session?.accessToken) {
      setSubmitError("Vui lòng đăng nhập lại để tiếp tục.");
      return;
    }
    setSubmitError(null);

    try {
      // Chỉ gửi MÃ, không gửi số tiền giảm — máy chủ tự tính lại.
      const order = await createOrder(
        { ...values, items, couponCode: coupon?.code },
        session.accessToken
      );

      setOrderPlaced(true);

      if (values.paymentMethod === "VNPAY") {
        const { paymentUrl } = await createVnpayPaymentUrl(order.id, session.accessToken);
        clearCart();
        window.location.assign(paymentUrl);
        return;
      }

      clearCart();
      router.push(`/orders/${order.id}?placed=1`);
    } catch (error) {
      setSubmitError(error instanceof ApiError ? error.message : "Đã có lỗi xảy ra, vui lòng thử lại");
    }
  }

  if (!mounted || items.length === 0) {
    return <div className="min-h-[60vh]" />;
  }

  const subtotal = cartTotalPrice(items);
  // Phí ship xét trên giá trị hàng TRƯỚC khi giảm, khớp với cách máy chủ tính.
  const shippingFee = subtotal >= FREE_SHIPPING_THRESHOLD ? 0 : STANDARD_SHIPPING_FEE;
  const discount = coupon?.discountAmount ?? 0;
  const total = subtotal - discount + shippingFee;

  return (
    <div className="mx-auto max-w-5xl px-4 py-6 sm:px-6 lg:px-8">
      <h1 className="mb-6 text-xl font-bold text-navy-900">Thanh toán</h1>

      <div className="grid gap-8 lg:grid-cols-[1fr_360px]">
        <form onSubmit={handleSubmit(onSubmit)} className="space-y-6">
          <div className="rounded-xl border border-navy-100 p-5">
            <h2 className="mb-4 text-sm font-semibold text-navy-900">Thông tin giao hàng</h2>
            <div className="space-y-4">
              <FormField label="Họ và tên người nhận" error={errors.shippingName?.message} {...register("shippingName")} />
              <FormField
                label="Số điện thoại"
                type="tel"
                error={errors.shippingPhone?.message}
                {...register("shippingPhone")}
              />
              <div>
                <label htmlFor="shippingAddress" className="mb-1.5 block text-sm font-medium text-navy-800">
                  Địa chỉ giao hàng
                </label>
                <textarea
                  id="shippingAddress"
                  rows={2}
                  className={cn(
                    "w-full rounded-lg border px-3 py-2.5 text-sm text-navy-900 placeholder:text-navy-400 focus:outline-none focus:ring-2",
                    errors.shippingAddress
                      ? "border-red-400 focus:ring-red-200"
                      : "border-navy-200 focus:border-navy-400 focus:ring-navy-100"
                  )}
                  placeholder="Số nhà, đường, phường/xã, quận/huyện, tỉnh/thành phố"
                  {...register("shippingAddress")}
                />
                {errors.shippingAddress && (
                  <p className="mt-1 text-xs text-red-600">{errors.shippingAddress.message}</p>
                )}
              </div>
              <div>
                <label htmlFor="note" className="mb-1.5 block text-sm font-medium text-navy-800">
                  Ghi chú (không bắt buộc)
                </label>
                <textarea
                  id="note"
                  rows={2}
                  className="w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm text-navy-900 placeholder:text-navy-400 focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
                  placeholder="Ví dụ: giao giờ hành chính"
                  {...register("note")}
                />
              </div>
            </div>
          </div>

          <div className="rounded-xl border border-navy-100 p-5">
            <h2 className="mb-4 text-sm font-semibold text-navy-900">Phương thức thanh toán</h2>
            <div className="space-y-3">
              <label
                className={cn(
                  "flex cursor-pointer items-center gap-3 rounded-lg border p-4",
                  paymentMethod === "COD" ? "border-navy-900 bg-navy-50" : "border-navy-100"
                )}
              >
                <input type="radio" value="COD" className="h-4 w-4" {...register("paymentMethod")} />
                <Banknote className="h-5 w-5 text-navy-700" />
                <div>
                  <p className="text-sm font-medium text-navy-900">Thanh toán khi nhận hàng (COD)</p>
                  <p className="text-xs text-navy-500">Trả tiền mặt khi shipper giao hàng</p>
                </div>
              </label>

              <label
                className={cn(
                  "flex cursor-pointer items-center gap-3 rounded-lg border p-4",
                  paymentMethod === "VNPAY" ? "border-navy-900 bg-navy-50" : "border-navy-100"
                )}
              >
                <input type="radio" value="VNPAY" className="h-4 w-4" {...register("paymentMethod")} />
                <Landmark className="h-5 w-5 text-navy-700" />
                <div>
                  <p className="text-sm font-medium text-navy-900">Thanh toán qua VNPay</p>
                  <p className="text-xs text-navy-500">Thẻ ATM/QR/Ví điện tử qua cổng VNPay</p>
                </div>
              </label>
            </div>
          </div>

          {submitError && <p className="rounded-md bg-red-50 px-3 py-2 text-sm text-red-600">{submitError}</p>}

          <Button type="submit" variant="gold" size="lg" className="w-full" isLoading={isSubmitting}>
            Đặt hàng
          </Button>
        </form>

        <aside className="h-fit rounded-xl border border-navy-100 p-5">
          <h2 className="mb-4 text-sm font-semibold text-navy-900">Đơn hàng ({items.length} sản phẩm)</h2>
          <div className="max-h-80 space-y-3 overflow-y-auto">
            {items.map((item) => (
              <div key={item.productId} className="flex items-center gap-3">
                <div className="relative h-12 w-12 shrink-0 overflow-hidden rounded-md bg-navy-50">
                  <Image
                    src={item.thumbnailUrl || "https://placehold.co/100x100/eef2f7/14294a.png?text=SP"}
                    alt={item.name}
                    fill
                    sizes="48px"
                    className="object-cover"
                  />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="line-clamp-1 text-xs font-medium text-navy-900">{item.name}</p>
                  <div className="mt-1 flex items-center gap-1">
                    <button
                      type="button"
                      aria-label={`Giảm số lượng ${item.name}`}
                      onClick={() => changeQuantity(item.productId, item.quantity - 1)}
                      disabled={item.quantity <= 1 || isSubmitting}
                      className="rounded border border-navy-200 p-1 text-navy-700 hover:bg-navy-50 disabled:opacity-40"
                    >
                      <Minus className="h-3 w-3" />
                    </button>
                    <span className="w-7 text-center text-xs font-medium tabular-nums text-navy-900">
                      {item.quantity}
                    </span>
                    <button
                      type="button"
                      aria-label={`Tăng số lượng ${item.name}`}
                      onClick={() => changeQuantity(item.productId, item.quantity + 1)}
                      disabled={item.quantity >= item.stockQuantity || isSubmitting}
                      className="rounded border border-navy-200 p-1 text-navy-700 hover:bg-navy-50 disabled:opacity-40"
                    >
                      <Plus className="h-3 w-3" />
                    </button>
                  </div>
                </div>
                <div className="flex shrink-0 flex-col items-end gap-1">
                  <p className="text-xs font-semibold text-navy-900">
                    {formatCurrency((item.salePrice ?? item.price) * item.quantity)}
                  </p>
                  <button
                    type="button"
                    aria-label={`Xóa ${item.name} khỏi đơn`}
                    onClick={() => handleRemoveItem(item.productId)}
                    disabled={isSubmitting}
                    className="rounded p-1 text-navy-400 transition-colors hover:bg-red-50 hover:text-red-600 disabled:opacity-40"
                  >
                    <Trash2 className="h-3.5 w-3.5" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          <div className="mt-4 border-t border-navy-100 pt-4">
            <p className="mb-2 text-sm font-semibold text-navy-900">Mã khuyến mãi</p>
            <CouponInput
              subtotal={subtotal}
              items={items.map(({ productId, quantity }) => ({ productId, quantity }))}
              accessToken={session?.accessToken}
              applied={coupon}
              onApplied={setCoupon}
              disabled={isSubmitting}
            />
          </div>

          <div className="mt-4 space-y-2 border-t border-navy-100 pt-4 text-sm">
            <div className="flex justify-between text-navy-600">
              <span>Tạm tính</span>
              <span>{formatCurrency(subtotal)}</span>
            </div>
            {discount > 0 && (
              <div className="flex justify-between font-medium text-green-700">
                <span>Giảm giá ({coupon?.code})</span>
                <span>-{formatCurrency(discount)}</span>
              </div>
            )}
            <div className="flex justify-between text-navy-600">
              <span>Phí vận chuyển</span>
              <span>{shippingFee === 0 ? "Miễn phí" : formatCurrency(shippingFee)}</span>
            </div>
            <div className="flex justify-between border-t border-navy-100 pt-2 text-base font-semibold text-navy-900">
              <span>Tổng cộng</span>
              <span className="text-gold-600">{formatCurrency(total)}</span>
            </div>
          </div>
        </aside>
      </div>
    </div>
  );
}
