"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { adjustInventory, updateInventoryThreshold } from "@/lib/backoffice";

export function InventoryActions({ token, productId, stockQuantity, minStockQuantity }: {
  token: string; productId: number; stockQuantity: number; minStockQuantity: number;
}) {
  const router = useRouter();
  const [busy, setBusy] = useState(false);
  async function adjust() {
    const text = window.prompt("Số lượng tồn thực tế:", String(stockQuantity));
    if (text == null) return;
    const quantity = Number(text);
    if (!Number.isInteger(quantity) || quantity < 0) return window.alert("Số lượng phải là số nguyên không âm.");
    const reason = window.prompt("Lý do điều chỉnh (bắt buộc):", "Kiểm kê thực tế");
    if (!reason?.trim()) return;
    setBusy(true);
    try { await adjustInventory(token, productId, quantity, reason.trim()); router.refresh(); }
    catch (error) { window.alert(error instanceof Error ? error.message : "Không thể điều chỉnh tồn kho"); }
    finally { setBusy(false); }
  }
  async function threshold() {
    const text = window.prompt("Cảnh báo khi tồn nhỏ hơn hoặc bằng:", String(minStockQuantity));
    if (text == null) return;
    const value = Number(text);
    if (!Number.isInteger(value) || value < 0) return window.alert("Ngưỡng phải là số nguyên không âm.");
    setBusy(true);
    try { await updateInventoryThreshold(token, productId, value); router.refresh(); }
    catch (error) { window.alert(error instanceof Error ? error.message : "Không thể cập nhật ngưỡng"); }
    finally { setBusy(false); }
  }
  return <div className="flex gap-2 whitespace-nowrap">
    <button disabled={busy} onClick={adjust} className="text-xs font-medium text-blue-700 hover:underline disabled:opacity-50">Điều chỉnh</button>
    <button disabled={busy} onClick={threshold} className="text-xs text-navy-500 hover:underline disabled:opacity-50">Đặt ngưỡng</button>
  </div>;
}
