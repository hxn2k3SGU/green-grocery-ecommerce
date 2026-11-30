"use client";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { reviewReturn } from "@/lib/backoffice";
import type { MerchandiseReturn, ReturnStatus } from "@/types";

export function ReturnActions({ token, value }: { token: string; value: MerchandiseReturn }) {
  const router = useRouter(); const [busy, setBusy] = useState(false);
  async function act(status: ReturnStatus) {
    const note = status === "REJECTED" ? window.prompt("Lý do từ chối:") : undefined;
    if (status === "REJECTED" && !note?.trim()) return;
    if (status === "COMPLETED" && !window.confirm("Xác nhận đã nhận hàng và hoàn số lượng vào kho?")) return;
    setBusy(true); try { await reviewReturn(token, value.id, status, note ?? undefined); router.refresh(); }
    catch (e) { window.alert(e instanceof Error ? e.message : "Không thể xử lý yêu cầu"); } finally { setBusy(false); }
  }
  if (value.status === "REQUESTED") return <div className="flex gap-2"><button disabled={busy} onClick={() => act("APPROVED")} className="text-green-700 hover:underline">Duyệt</button><button disabled={busy} onClick={() => act("REJECTED")} className="text-red-600 hover:underline">Từ chối</button></div>;
  if (value.status === "APPROVED") return <button disabled={busy} onClick={() => act("COMPLETED")} className="text-green-700 hover:underline">Đã nhận hàng</button>;
  return null;
}
