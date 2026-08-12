"use client";
export function InvoicePrintButton({ orderId, token }: { orderId: number; token: string }) {
  async function print() {
    const base = process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080/api";
    const response = await fetch(`${base}/orders/${orderId}/invoice/print`, { headers: { Authorization: `Bearer ${token}` } });
    if (!response.ok) return window.alert("Không thể tải hóa đơn");
    const url = URL.createObjectURL(new Blob([await response.text()], { type: "text/html" })); window.open(url, "_blank", "noopener,noreferrer");
    setTimeout(() => URL.revokeObjectURL(url), 60_000);
  }
  return <button onClick={print} className="rounded-lg border px-3 py-2 text-sm">In hóa đơn</button>;
}
