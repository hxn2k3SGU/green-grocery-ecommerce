import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { auth } from "@/auth";
import { ApiError } from "@/lib/api";
import { getPurchaseById } from "@/lib/backoffice";
import { formatCurrency, formatDate } from "@/lib/utils";
import PurchaseActions from "@/components/admin/PurchaseActions";
import type { PurchaseStatus } from "@/types";

export const metadata: Metadata = { title: "Chi tiết phiếu nhập" };

const STATUS_STYLES: Record<PurchaseStatus, { label: string; className: string }> = {
  DRAFT: { label: "Nháp — chưa vào kho", className: "bg-amber-100 text-amber-700" },
  RECEIVED: { label: "Đã nhận hàng", className: "bg-green-100 text-green-700" },
  CANCELLED: { label: "Đã huỷ", className: "bg-navy-100 text-navy-600" },
};

export default async function PurchaseDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const session = await auth();
  if (!session?.accessToken) return null;

  let purchase;
  try {
    purchase = await getPurchaseById(id, session.accessToken);
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      notFound();
    }
    throw error;
  }

  const status = STATUS_STYLES[purchase.status];

  return (
    <div className="max-w-4xl">
      <Link
        href="/admin/purchases"
        className="mb-4 inline-flex items-center gap-1 text-sm text-navy-500 hover:text-navy-900"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>

      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="font-mono text-xl font-bold text-navy-900">{purchase.code}</h1>
          <p className="mt-1 text-sm text-navy-500">
            Lập ngày {formatDate(purchase.createdAt)}
            {purchase.createdByName && ` bởi ${purchase.createdByName}`}
          </p>
        </div>
        <span className={`rounded-full px-3 py-1.5 text-sm font-medium ${status.className}`}>
          {status.label}
        </span>
      </div>

      <div className="mb-5 grid gap-4 sm:grid-cols-2">
        <InfoCard label="Nhà cung cấp" value={purchase.supplierName} />
        <InfoCard
          label="Ngày nhận hàng"
          value={purchase.receivedAt ? formatDate(purchase.receivedAt) : "Chưa nhận"}
        />
      </div>

      {purchase.note && (
        <div className="mb-5 rounded-xl border border-navy-100 bg-white p-4">
          <p className="text-xs text-navy-500">Ghi chú</p>
          <p className="mt-1 text-sm text-navy-800">{purchase.note}</p>
        </div>
      )}

      <div className="mb-5 overflow-x-auto rounded-xl border border-navy-100 bg-white">
        <table className="w-full text-sm">
          <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
            <tr>
              <th className="px-4 py-3">Sản phẩm</th>
              <th className="px-4 py-3 text-right">Số lượng</th>
              <th className="px-4 py-3 text-right">Giá nhập</th>
              <th className="px-4 py-3 text-right">Thành tiền</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-navy-100">
            {purchase.items.map((item) => (
              <tr key={item.id}>
                <td className="px-4 py-3 font-medium text-navy-900">{item.productName}</td>
                <td className="px-4 py-3 text-right text-navy-700">{item.quantity}</td>
                <td className="px-4 py-3 text-right text-navy-700">{formatCurrency(item.unitCost)}</td>
                <td className="px-4 py-3 text-right font-medium text-navy-900">
                  {formatCurrency(item.lineTotal)}
                </td>
              </tr>
            ))}
          </tbody>
          <tfoot className="border-t border-navy-100 bg-navy-50/50">
            <tr>
              <td colSpan={3} className="px-4 py-3 text-right font-medium text-navy-600">
                Tổng tiền hàng
              </td>
              <td className="px-4 py-3 text-right text-lg font-bold text-navy-900">
                {formatCurrency(purchase.totalAmount)}
              </td>
            </tr>
          </tfoot>
        </table>
      </div>

      <PurchaseActions purchase={purchase} />

      {purchase.status === "RECEIVED" && (
        <p className="mt-3 text-xs text-navy-400">
          Phiếu đã nhận hàng nên bị khoá: tồn kho đã tăng và giá vốn đã được tính lại theo phiếu này.
          Cho sửa tiếp sẽ khiến hàng bị cộng vào kho hai lần.
        </p>
      )}
    </div>
  );
}

function InfoCard({ label, value }: { label: string; value: string }) {
  return (
    <div className="rounded-xl border border-navy-100 bg-white p-4">
      <p className="text-xs text-navy-500">{label}</p>
      <p className="mt-1 font-medium text-navy-900">{value}</p>
    </div>
  );
}
