import { auth } from "@/auth";
import { getAdminReturns } from "@/lib/backoffice";
import { formatCurrency, formatDate } from "@/lib/utils";
import { ReturnActions } from "@/components/admin/ReturnActions";
import type { ReturnStatus } from "@/types";

export default async function ReturnsPage({ searchParams }: { searchParams: Promise<{ status?: ReturnStatus }> }) {
  const { status } = await searchParams; const session = await auth(); if (!session?.accessToken) return null;
  const result = await getAdminReturns(session.accessToken, status);
  return <div><h1 className="text-xl font-bold text-navy-900">Đổi trả hàng</h1><p className="mb-5 mt-1 text-sm text-navy-500">Duyệt yêu cầu và xác nhận hàng thực tế về kho.</p>
    <form className="mb-4"><select name="status" defaultValue={status ?? ""} className="rounded-lg border px-3 py-2 text-sm"><option value="">Tất cả trạng thái</option>{["REQUESTED","APPROVED","REJECTED","COMPLETED"].map(s => <option key={s}>{s}</option>)}</select><button className="ml-2 rounded bg-navy-900 px-3 py-2 text-sm text-white">Lọc</button></form>
    <div className="space-y-3">{result.items.map(value => <article key={value.id} className="rounded-xl border border-navy-100 bg-white p-4"><div className="flex flex-wrap justify-between gap-3"><div><strong>{value.returnCode}</strong><span className="ml-2 rounded-full bg-navy-50 px-2 py-1 text-xs">{value.status}</span><p className="text-xs text-navy-500">Đơn {value.orderCode} · {formatDate(value.requestedAt)}</p></div><ReturnActions token={session.accessToken} value={value} /></div><p className="mt-3 text-sm">Lý do: {value.reason}</p><ul className="mt-2 text-sm text-navy-600">{value.items.map(i => <li key={i.orderItemId}>{i.productName} × {i.quantity} — {formatCurrency(i.refundAmount)}</li>)}</ul><p className="mt-2 text-right font-semibold">Dự kiến hoàn: {formatCurrency(value.refundAmount)}</p></article>)}</div>
  </div>;
}
