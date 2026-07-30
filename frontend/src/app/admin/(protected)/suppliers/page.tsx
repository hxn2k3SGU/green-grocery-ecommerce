import type { Metadata } from "next";
import Link from "next/link";
import { Pencil, Plus, Truck } from "lucide-react";
import { auth } from "@/auth";
import { getSuppliers } from "@/lib/backoffice";
import Button from "@/components/ui/Button";
import DeleteButton from "@/components/admin/DeleteButton";

export const metadata: Metadata = { title: "Nhà cung cấp" };

export default async function SuppliersPage({
  searchParams,
}: {
  searchParams: Promise<{ keyword?: string }>;
}) {
  const { keyword } = await searchParams;
  const session = await auth();
  if (!session?.accessToken) return null;

  const result = await getSuppliers(session.accessToken, keyword, 0, 100);

  return (
    <div>
      <div className="mb-6 flex items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Nhà cung cấp ({result.totalItems})</h1>
          <p className="mt-1 text-sm text-navy-500">Nguồn hàng của cửa hàng, dùng khi lập phiếu nhập.</p>
        </div>
        <Link href="/admin/suppliers/new">
          <Button variant="gold">
            <Plus className="h-4 w-4" /> Thêm nhà cung cấp
          </Button>
        </Link>
      </div>

      <form className="mb-4 flex flex-wrap items-center gap-3">
        <input
          name="keyword"
          defaultValue={keyword ?? ""}
          placeholder="Tìm theo tên nhà cung cấp..."
          className="min-w-[16rem] flex-1 rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900"
        />
        <button
          type="submit"
          className="rounded-lg bg-navy-900 px-4 py-2 text-sm font-medium text-white hover:bg-navy-800"
        >
          Tìm
        </button>
        {keyword && (
          <Link href="/admin/suppliers" className="text-sm text-navy-500 hover:underline">
            Xoá lọc
          </Link>
        )}
      </form>

      {result.items.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-xl border border-dashed border-navy-200 py-20 text-center">
          <Truck className="h-12 w-12 text-navy-200" />
          <p className="text-navy-500">Chưa có nhà cung cấp nào.</p>
          <Link href="/admin/suppliers/new" className="text-sm font-medium text-navy-900 hover:underline">
            Thêm nhà cung cấp đầu tiên
          </Link>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
          <table className="w-full text-sm">
            <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
              <tr>
                <th className="px-4 py-3">Nhà cung cấp</th>
                <th className="px-4 py-3">Người liên hệ</th>
                <th className="px-4 py-3">Điện thoại</th>
                <th className="px-4 py-3">Địa chỉ</th>
                <th className="px-4 py-3">Trạng thái</th>
                <th className="px-4 py-3 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-navy-100">
              {result.items.map((s) => (
                <tr key={s.id}>
                  <td className="px-4 py-3">
                    <p className="font-medium text-navy-900">{s.name}</p>
                    {s.taxCode && <p className="mt-0.5 text-xs text-navy-400">MST: {s.taxCode}</p>}
                  </td>
                  <td className="px-4 py-3 text-navy-600">{s.contactPerson ?? "—"}</td>
                  <td className="px-4 py-3 text-navy-600">{s.phone ?? "—"}</td>
                  <td className="max-w-xs px-4 py-3 text-navy-600">
                    <span className="line-clamp-1">{s.address ?? "—"}</span>
                  </td>
                  <td className="px-4 py-3">
                    {s.isActive ? (
                      <span className="rounded-full bg-green-100 px-2 py-1 text-xs font-medium text-green-700">
                        Đang hợp tác
                      </span>
                    ) : (
                      <span className="rounded-full bg-navy-100 px-2 py-1 text-xs font-medium text-navy-600">
                        Ngừng hợp tác
                      </span>
                    )}
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex items-center justify-end gap-1">
                      <Link
                        href={`/admin/suppliers/${s.id}/edit`}
                        className="rounded-md p-1.5 text-navy-400 hover:bg-navy-50 hover:text-navy-900"
                        aria-label="Sửa"
                      >
                        <Pencil className="h-4 w-4" />
                      </Link>
                      <DeleteButton
                        resource="suppliers"
                        id={s.id}
                        confirmMessage={`Xoá nhà cung cấp "${s.name}"?`}
                      />
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
