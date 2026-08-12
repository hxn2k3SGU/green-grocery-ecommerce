import { apiFetch, buildQueryString } from "@/lib/api";
import type { Coupon, PageResponse, ValidatedCoupon } from "@/types";

/**
 * Xem thử mã khuyến mãi. Số tiền trả về CHỈ để hiển thị cho khách xem trước —
 * khi đặt hàng, máy chủ tính lại từ đầu và chỉ nhận mã, không nhận số tiền.
 */
export function validateCoupon(
  payload: { code: string; subtotal: number; items: { productId: number; quantity: number }[] },
  token: string
): Promise<ValidatedCoupon> {
  return apiFetch<ValidatedCoupon>("/coupons/validate", {
    method: "POST",
    token,
    body: JSON.stringify(payload),
  });
}

// ---------------------------------------------------------------------------
// Quản trị
// ---------------------------------------------------------------------------

export interface CouponPayload {
  code: string;
  description?: string;
  discountType: "PERCENT" | "FIXED";
  discountValue: number;
  maxDiscountAmount?: number | null;
  minOrderAmount?: number;
  usageLimit?: number | null;
  perCustomerLimit?: number | null;
  firstOrderOnly?: boolean;
  categoryIds?: number[];
  productIds?: number[];
  startsAt?: string | null;
  expiresAt?: string | null;
  isActive?: boolean;
}

export function getAdminCoupons(token: string, page = 0, size = 50): Promise<PageResponse<Coupon>> {
  const qs = buildQueryString({ page, size });
  return apiFetch<PageResponse<Coupon>>(`/admin/coupons${qs}`, { token, cache: "no-store" });
}

export function getAdminCouponById(id: number | string, token: string): Promise<Coupon> {
  return apiFetch<Coupon>(`/admin/coupons/${id}`, { token, cache: "no-store" });
}

export function createCoupon(payload: CouponPayload, token: string): Promise<Coupon> {
  return apiFetch<Coupon>("/admin/coupons", {
    method: "POST",
    token,
    body: JSON.stringify(payload),
  });
}

export function updateCoupon(id: number, payload: CouponPayload, token: string): Promise<Coupon> {
  return apiFetch<Coupon>(`/admin/coupons/${id}`, {
    method: "PUT",
    token,
    body: JSON.stringify(payload),
  });
}

export function deleteCoupon(id: number, token: string): Promise<void> {
  return apiFetch<void>(`/admin/coupons/${id}`, { method: "DELETE", token });
}
