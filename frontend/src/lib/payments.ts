import { apiFetch } from "@/lib/api";

export function createVnpayPaymentUrl(orderId: number, token: string): Promise<{ paymentUrl: string }> {
  return apiFetch<{ paymentUrl: string }>("/payments/vnpay/create-url", {
    method: "POST",
    token,
    body: JSON.stringify({ orderId }),
  });
}

export interface VnpayReturnResult {
  success: boolean;
  orderCode: string | null;
  message: string;
}

export function confirmVnpayReturn(queryString: string): Promise<VnpayReturnResult> {
  return apiFetch<VnpayReturnResult>(`/payments/vnpay/return?${queryString}`, { cache: "no-store" });
}
