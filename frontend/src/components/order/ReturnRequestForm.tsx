"use client";
import { useState } from "react";
import { useRouter } from "next/navigation";
import { createMyReturn } from "@/lib/orders";
import type { Order } from "@/types";

export function ReturnRequestForm({ order, token }: { order: Order; token: string }) {
  const router = useRouter(); const [open, setOpen] = useState(false); const [reason, setReason] = useState("");
  const [counts, setCounts] = useState<Record<number, number>>(Object.fromEntries(order.items.map(i => [i.id, 0])));
  const [busy, setBusy] = useState(false);
  async function submit() {
    const items = order.items.map(i => ({ orderItemId: i.id, quantity: counts[i.id] || 0 })).filter(i => i.quantity > 0);
    if (!reason.trim() || !items.length) return window.alert("Vui lòng nhập lý do và chọn ít nhất một sản phẩm.");
    setBusy(true); try { await createMyReturn(order.id, token, { reason: reason.trim(), items }); setOpen(false); router.refresh(); }
    catch (e) { window.alert(e instanceof Error ? e.message : "Không thể gửi yêu cầu"); } finally { setBusy(false); }
  }
  if (!open) return <button onClick={() => setOpen(true)} className="mt-4 rounded-lg border border-navy-300 px-4 py-2 text-sm">Yêu cầu trả hàng</button>;
  return <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 p-4"><h3 className="font-semibold">Yêu cầu trả hàng</h3><input value={reason} onChange={e => setReason(e.target.value)} placeholder="Lý do trả hàng" className="mt-3 w-full rounded border px-3 py-2 text-sm" />
    <div className="mt-3 space-y-2">{order.items.map(i => <label key={i.id} className="flex items-center justify-between gap-3 text-sm"><span>{i.productName} (đã mua {i.quantity})</span><input type="number" min={0} max={i.quantity} value={counts[i.id]} onChange={e => setCounts({...counts,[i.id]:Math.min(i.quantity,Math.max(0,Number(e.target.value)))})} className="w-20 rounded border px-2 py-1" /></label>)}</div>
    <div className="mt-3 flex gap-2"><button disabled={busy} onClick={submit} className="rounded bg-navy-900 px-3 py-2 text-sm text-white">Gửi yêu cầu</button><button onClick={() => setOpen(false)} className="text-sm">Đóng</button></div></div>;
}
