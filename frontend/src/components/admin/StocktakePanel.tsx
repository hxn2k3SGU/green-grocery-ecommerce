"use client";

import { useMemo, useState } from "react";
import { useRouter } from "next/navigation";
import { cancelStocktake, completeStocktake, createStocktake } from "@/lib/backoffice";
import type { InventoryItem, Stocktake } from "@/types";

export function StocktakePanel({ token, products, stocktakes }: { token: string; products: InventoryItem[]; stocktakes: Stocktake[] }) {
  const router = useRouter(); const [creating, setCreating] = useState(false); const [busy, setBusy] = useState(false);
  const [note, setNote] = useState("");
  const initial = useMemo(() => Object.fromEntries(products.map(p => [p.id, String(p.stockQuantity)])), [products]);
  const [counts, setCounts] = useState<Record<number, string>>(initial);
  async function create() {
    const items = products.map(p => ({ productId: p.id, countedQuantity: Number(counts[p.id]) }))
      .filter(item => Number.isInteger(item.countedQuantity) && item.countedQuantity >= 0);
    if (!items.length) return window.alert("Không có sản phẩm hợp lệ để kiểm kê.");
    setBusy(true); try { await createStocktake(token, note, items); setCreating(false); router.refresh(); }
    catch (e) { window.alert(e instanceof Error ? e.message : "Không thể tạo phiếu"); } finally { setBusy(false); }
  }
  async function act(id: number, action: "complete" | "cancel") {
    if (action === "complete" && !window.confirm("Chốt phiếu sẽ cập nhật tồn kho theo số đếm. Tiếp tục?")) return;
    setBusy(true); try {
      if (action === "complete") await completeStocktake(token, id);
      else await cancelStocktake(token, id);
      router.refresh();
    }
    catch (e) { window.alert(e instanceof Error ? e.message : "Không thể xử lý phiếu"); } finally { setBusy(false); }
  }
  return <section className="mt-6 rounded-xl border border-navy-100 bg-white p-4">
    <div className="flex items-center justify-between"><div><h2 className="font-semibold text-navy-900">Phiếu kiểm kê</h2><p className="text-xs text-navy-500">Đối chiếu số đếm thực tế và chốt chênh lệch vào sổ kho.</p></div>
      <button onClick={() => setCreating(!creating)} className="rounded-lg bg-navy-900 px-3 py-2 text-sm text-white">{creating ? "Đóng" : "Tạo phiếu"}</button></div>
    {creating && <div className="mt-4 border-t pt-4"><input value={note} onChange={e => setNote(e.target.value)} placeholder="Ghi chú ca kiểm kê" className="mb-3 w-full rounded border px-3 py-2 text-sm" />
      <div className="max-h-80 overflow-auto"><table className="w-full text-sm"><thead><tr><th className="text-left">Sản phẩm</th><th>Tồn hệ thống</th><th>Số đếm</th></tr></thead><tbody>{products.map(p => <tr key={p.id} className="border-t"><td className="py-2">{p.name}</td><td className="text-center">{p.stockQuantity}</td><td className="text-center"><input type="number" min={0} value={counts[p.id]} onChange={e => setCounts({...counts, [p.id]: e.target.value})} className="w-24 rounded border px-2 py-1" /></td></tr>)}</tbody></table></div>
      <button disabled={busy} onClick={create} className="mt-3 rounded bg-gold-500 px-4 py-2 text-sm font-medium disabled:opacity-50">Lưu phiếu nháp</button></div>}
    <div className="mt-4 space-y-2">{stocktakes.map(s => <div key={s.id} className="flex flex-wrap items-center justify-between gap-3 rounded-lg border p-3 text-sm"><div><strong>{s.code}</strong><span className="ml-2 text-navy-500">{s.status}</span><p className="text-xs text-navy-400">{s.items.length} mặt hàng · {new Date(s.createdAt).toLocaleString("vi-VN")}</p></div>{s.status === "DRAFT" && <div className="flex gap-2"><button disabled={busy} onClick={() => act(s.id,"complete")} className="text-green-700 hover:underline">Chốt phiếu</button><button disabled={busy} onClick={() => act(s.id,"cancel")} className="text-red-600 hover:underline">Hủy</button></div>}</div>)}</div>
  </section>;
}
