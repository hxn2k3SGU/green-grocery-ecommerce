"use client";
import { API_BASE_URL } from "@/lib/config";

export function InvoicePrintButton({ orderId, token }: { orderId: number; token: string }) {
  async function print() {
    const response = await fetch(`${API_BASE_URL}/orders/${orderId}/invoice/print`, { headers: { Authorization: `Bearer ${token}` } });
    if (!response.ok) return window.alert("Không thể tải hóa đơn");
    const url = URL.createObjectURL(new Blob([await response.text()], { type: "text/html" })); window.open(url, "_blank", "noopener,noreferrer");
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  }
  return <button onClick={print} className="rounded-lg border px-3 py-2 text-sm">In hóa đơn</button>;
}
