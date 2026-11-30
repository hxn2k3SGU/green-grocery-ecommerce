"use client";
import { API_BASE_URL } from "@/lib/config";

export function ExportOrdersButton({ token }: { token: string }) {
  async function download() {
    const response=await fetch(`${API_BASE_URL}/admin/exports/orders.csv`,{headers:{Authorization:`Bearer ${token}`}});
    if(!response.ok)return alert("Không thể xuất dữ liệu");
    const url=URL.createObjectURL(await response.blob()); const link=document.createElement("a"); link.href=url; link.download="orders.csv"; link.click(); URL.revokeObjectURL(url);
  }
  return <button onClick={download} className="rounded-lg border border-navy-300 px-3 py-2 text-sm">Xuất CSV</button>;
}
