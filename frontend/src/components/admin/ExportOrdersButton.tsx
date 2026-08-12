"use client";
export function ExportOrdersButton({ token }: { token: string }) {
  async function download() {
    const base=process.env.NEXT_PUBLIC_API_URL??"http://localhost:8080/api";
    const response=await fetch(`${base}/admin/exports/orders.csv`,{headers:{Authorization:`Bearer ${token}`}});
    if(!response.ok)return alert("Không thể xuất dữ liệu");
    const url=URL.createObjectURL(await response.blob()); const link=document.createElement("a"); link.href=url; link.download="orders.csv"; link.click(); URL.revokeObjectURL(url);
  }
  return <button onClick={download} className="rounded-lg border border-navy-300 px-3 py-2 text-sm">Xuất CSV</button>;
}
