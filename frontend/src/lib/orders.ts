import { apiFetch, buildQueryString } from "@/lib/api";
import type { CartItem } from "@/store/cartStore";
import type { CheckoutFormValues } from "@/lib/validations/checkout";
import type { Order, PageResponse } from "@/types";

export interface CreateOrderPayload extends CheckoutFormValues {
  items: CartItem[];
  /** Chỉ gửi MÃ. Số tiền giảm do máy chủ tự tính, gửi lên cũng bị bỏ qua. */
  couponCode?: string;
}

export function createOrder(payload: CreateOrderPayload, token: string): Promise<Order> {
  return apiFetch<Order>("/orders", {
    method: "POST",
    token,
    body: JSON.stringify({
      shippingName: payload.shippingName,
      shippingPhone: payload.shippingPhone,
      shippingAddress: payload.shippingAddress,
      note: payload.note || undefined,
      paymentMethod: payload.paymentMethod,
      items: payload.items.map((item) => ({ productId: item.productId, quantity: item.quantity })),
      couponCode: payload.couponCode || undefined,
    }),
  });
}

export function getMyOrders(token: string, page = 0, size = 10): Promise<PageResponse<Order>> {
  const qs = buildQueryString({ page, size });
  return apiFetch<PageResponse<Order>>(`/orders${qs}`, { token, cache: "no-store" });
}

export function getMyOrderById(id: number | string, token: string): Promise<Order> {
  return apiFetch<Order>(`/orders/${id}`, { token, cache: "no-store" });
}
