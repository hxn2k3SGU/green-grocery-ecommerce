import type { Metadata } from "next";
import Link from "next/link";
import { Plus, ShoppingBag } from "lucide-react";
import { auth } from "@/auth";
import { getPurchases } from "@/lib/backoffice";
import { formatCurrency, formatDate } from "@/lib/utils";
import Button from "@/components/ui/Button";
import type { PurchaseStatus } from "@/types";

export const metadata: Metadata = { title: "Phiếu nhập hàng" };

const STATUS_STYLES: Record<PurchaseStatus, { label: string; className: string }> = {
  DRAFT: { label: "Nháp", className: "bg-amber-100 text-amber-700" },
  RECEIVED: { label: "Đã nhận hàng", className: "bg-green-100 text-green-700" },
  CANCELLED: { label: "Đã huỷ", className: "bg-navy-100 text-navy-600" },
};

export default async function PurchasesPage({
  searchParams,
}: {
  searchParams: Promise<{ status?: string }>;
}) {
  const { status } = await searchParams;
  const session = await auth();
  if (!session?.accessToken) return null;

  const result = await getPurchases(session.accessToken, status, 0, 100);

  return (
    <div>
      <div className="mb-6 flex items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Phiếu nhập hàng ({result.totalItems})</h1>
          <p className="mt-1 text-sm text-navy-500">
            Nhận hàng sẽ cộng tồn kho và tính lại giá vốn theo bình quân gia quyền.
          </p>
        </div>
        <Link href="/admin/purchases/new">
          <Button variant="gold">
            <Plus className="h-4 w-4" /> Lập phiếu nhập
          </Button>
        </Link>
      </div>

      <div className="mb-4 flex flex-wrap gap-2">
        <FilterTab href="/admin/purchases" label="Tất cả" active={!status} />
        <FilterTab href="/admin/purchases?status=DRAFT" label="Nháp" active={status === "DRAFT"} />
        <FilterTab
          href="/admin/purchases?status=RECEIVED"
          label="Đã nhận hàng"
          active={status === "RECEIVED"}
        />
        <FilterTab href="/admin/purchases?status=CANCELLED" label="Đã huỷ" active={status === "CANCELLED"} />
      </div>

      {result.items.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-xl border border-dashed border-navy-200 py-20 text-center">
          <ShoppingBag className="h-12 w-12 text-navy-200" />
          <p className="text-navy-500">Chưa có phiếu nhập nào.</p>
          <Link href="/admin/purchases/new" className="text-sm font-medium text-navy-900 hover:underline">
            Lập phiếu nhập đầu tiên
          </Link>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
          <table className="w-full text-sm">
            <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
              <tr>
                <th className="px-4 py-3">Mã phiếu</th>
                <th className="px-4 py-3">Nhà cung cấp</th>
                <th className="px-4 py-3 text-center">Số mặt hàng</th>
                <th className="px-4 py-3 text-right">Tổng tiền</th>
                <th className="px-4 py-3">Ngày lập</th>
                <th className="px-4 py-3">Trạng thái</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-navy-100">
              {result.items.map((p) => {
                const style = STATUS_STYLES[p.status];
                return (
                  <tr key={p.id} className="hover:bg-navy-50/40">
                    <td className="px-4 py-3">
                      <Link
                        href={`/admin/purchases/${p.id}`}
                        className="font-mono font-semibold text-navy-900 hover:underline"
                      >
                        {p.code}
                      </Link>
                      {p.createdByName && (
                        <p className="mt-0.5 text-xs text-navy-400">Lập bởi {p.createdByName}</p>
                      )}
                    </td>
                    <td className="px-4 py-3 text-navy-700">{p.supplierName}</td>
                    <td className="px-4 py-3 text-center text-navy-600">{p.items.length}</td>
                    <td className="px-4 py-3 text-right font-semibold text-navy-900">
                      {formatCurrency(p.totalAmount)}
                    </td>
                    <td className="px-4 py-3 text-navy-600">{formatDate(p.createdAt)}</td>
                    <td className="px-4 py-3">
                      <span className={`rounded-full px-2 py-1 text-xs font-medium ${style.className}`}>
                        {style.label}
                      </span>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function FilterTab({ href, label, active }: { href: string; label: string; active: boolean }) {
  return (
    <Link
      href={href}
      className={`rounded-lg px-3 py-1.5 text-sm font-medium ${
        active ? "bg-navy-900 text-white" : "bg-white text-navy-600 hover:bg-navy-50"
      }`}
    >
      {label}
    </Link>
  );
}
