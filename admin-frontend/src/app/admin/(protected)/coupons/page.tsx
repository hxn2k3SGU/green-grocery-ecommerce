import Link from "next/link";
import type { Metadata } from "next";
import { Pencil, Plus, TicketPercent } from "lucide-react";
import { auth } from "@/auth";
import { getAdminCoupons } from "@/lib/coupons";
import { formatCurrency, formatDateOnly } from "@/lib/utils";
import Button from "@/components/ui/Button";
import DeleteButton from "@/components/admin/DeleteButton";
import type { Coupon } from "@/types";

export const metadata: Metadata = { title: "Quản lý khuyến mãi" };

/** Mô tả mức giảm bằng một câu ngắn thay vì bắt người đọc tự ghép các cột. */
function describeDiscount(c: Coupon): string {
  if (c.discountType === "PERCENT") {
    const cap = c.maxDiscountAmount ? `, tối đa ${formatCurrency(c.maxDiscountAmount)}` : "";
    return `Giảm ${c.discountValue}%${cap}`;
  }
  return `Giảm ${formatCurrency(c.discountValue)}`;
}

/** Vì sao mã không dùng được — trả về null nếu đang dùng tốt. */
function inactiveReason(c: Coupon): string | null {
  if (!c.isActive) return "Đã tắt";
  if (c.expiresAt && new Date(c.expiresAt) < new Date()) return "Hết hạn";
  if (c.startsAt && new Date(c.startsAt) > new Date()) return "Chưa bắt đầu";
  if (c.usageLimit != null && c.usedCount >= c.usageLimit) return "Hết lượt";
  return null;
}

export default async function AdminCouponsPage() {
  const session = await auth();
  if (!session?.accessToken) return null;

  const result = await getAdminCoupons(session.accessToken, 0, 100);

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-xl font-bold text-navy-900">
          Quản lý khuyến mãi ({result.totalItems})
        </h1>
        <Link href="/admin/coupons/new">
          <Button variant="gold">
            <Plus className="h-4 w-4" /> Thêm mã
          </Button>
        </Link>
      </div>

      {result.items.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-xl border border-dashed border-navy-200 py-20 text-center">
          <TicketPercent className="h-12 w-12 text-navy-200" />
          <p className="text-navy-500">Chưa có mã khuyến mãi nào.</p>
          <Link href="/admin/coupons/new" className="text-sm font-medium text-navy-900 hover:underline">
            Tạo mã đầu tiên
          </Link>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
          <table className="w-full text-sm">
            <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
              <tr>
                <th className="px-4 py-3">Mã</th>
                <th className="px-4 py-3">Mức giảm</th>
                <th className="px-4 py-3">Đơn tối thiểu</th>
                <th className="px-4 py-3">Lượt dùng</th>
                <th className="px-4 py-3">Hạn dùng</th>
                <th className="px-4 py-3">Trạng thái</th>
                <th className="px-4 py-3 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-navy-100">
              {result.items.map((c) => {
                const reason = inactiveReason(c);
                return (
                  <tr key={c.id}>
                    <td className="px-4 py-3">
                      <p className="font-mono font-semibold text-navy-900">{c.code}</p>
                      {c.description && (
                        <p className="mt-0.5 line-clamp-1 text-xs text-navy-500">{c.description}</p>
                      )}
                    </td>
                    <td className="px-4 py-3 text-navy-700">{describeDiscount(c)}</td>
                    <td className="px-4 py-3 text-navy-600">
                      {c.minOrderAmount > 0 ? formatCurrency(c.minOrderAmount) : "—"}
                    </td>
                    <td className="px-4 py-3 text-navy-600">
                      {c.usedCount}
                      {c.usageLimit != null ? ` / ${c.usageLimit}` : " / ∞"}
                    </td>
                    <td className="px-4 py-3 text-navy-600">
                      {c.expiresAt ? formatDateOnly(c.expiresAt) : "Không giới hạn"}
                    </td>
                    <td className="px-4 py-3">
                      {reason ? (
                        <span className="rounded-full bg-navy-100 px-2 py-1 text-xs font-medium text-navy-600">
                          {reason}
                        </span>
                      ) : (
                        <span className="rounded-full bg-green-100 px-2 py-1 text-xs font-medium text-green-700">
                          Đang chạy
                        </span>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center justify-end gap-1">
                        <Link
                          href={`/admin/coupons/${c.id}/edit`}
                          className="rounded-md p-1.5 text-navy-400 hover:bg-navy-50 hover:text-navy-900"
                          aria-label="Sửa"
                        >
                          <Pencil className="h-4 w-4" />
                        </Link>
                        <DeleteButton
                          resource="coupons"
                          id={c.id}
                          confirmMessage={`Xóa mã "${c.code}"? Các đơn hàng đã dùng mã này vẫn giữ nguyên thông tin giảm giá.`}
                        />
                      </div>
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
