import type { Metadata } from "next";
import Link from "next/link";
import { AlertTriangle, Boxes, PackageX, Wallet } from "lucide-react";
import { auth } from "@/auth";
import { getInventory, getInventorySummary, getStocktakes } from "@/lib/backoffice";
import { formatCurrency } from "@/lib/utils";
import type { InventoryItem } from "@/types";
import { InventoryActions } from "@/components/admin/InventoryActions";
import { StocktakePanel } from "@/components/admin/StocktakePanel";

export const metadata: Metadata = { title: "Tồn kho" };

const LEVEL_STYLES: Record<InventoryItem["stockLevel"], { label: string; className: string }> = {
  OUT_OF_STOCK: { label: "Hết hàng", className: "bg-red-100 text-red-700" },
  LOW: { label: "Sắp hết", className: "bg-amber-100 text-amber-700" },
  OK: { label: "Còn hàng", className: "bg-green-100 text-green-700" },
};

/**
 * Bảng tồn kho — cả nhân viên lẫn quản lý đều xem được.
 *
 * <p>Quản lý thấy thêm cột giá vốn và giá trị tồn kho. Việc cắt bớt dữ liệu do
 * BACKEND làm (trả về null cho nhân viên), trang này chỉ đơn giản là không có gì
 * để hiển thị — nên mở tab Network cũng không đọc được.
 */
export default async function InventoryPage({
  searchParams,
}: {
  searchParams: Promise<{ keyword?: string; low?: string }>;
}) {
  const { keyword, low } = await searchParams;
  const session = await auth();
  if (!session?.accessToken) return null;

  const lowStockOnly = low === "1";
  const isManager = session.user.role === "MANAGER";

  const [result, summary] = await Promise.all([
    getInventory(session.accessToken, { keyword, lowStockOnly, size: 200 }),
    getInventorySummary(session.accessToken),
  ]);
  const stocktakes = isManager ? await getStocktakes(session.accessToken) : null;

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-xl font-bold text-navy-900">Tồn kho</h1>
        <p className="mt-1 text-sm text-navy-500">
          {isManager
            ? "Số lượng còn lại, giá vốn và giá trị hàng đang nằm trong kho."
            : "Số lượng còn lại của từng mặt hàng."}
        </p>
      </div>

      {/* ------------------------------- Tóm tắt ------------------------------- */}
      <div className={`mb-6 grid gap-4 sm:grid-cols-2 ${isManager ? "xl:grid-cols-4" : "xl:grid-cols-3"}`}>
        <SummaryCard
          icon={<Boxes className="h-5 w-5" />}
          label="Mặt hàng"
          value={String(summary.totalProducts)}
          hint={`${summary.totalQuantity.toLocaleString("vi-VN")} đơn vị trong kho`}
        />
        <SummaryCard
          icon={<AlertTriangle className="h-5 w-5" />}
          label="Sắp hết (≤ 10)"
          value={String(summary.lowStockCount)}
          hint="Cần cân nhắc nhập thêm"
          tone={summary.lowStockCount > 0 ? "warning" : "default"}
        />
        <SummaryCard
          icon={<PackageX className="h-5 w-5" />}
          label="Đã hết hàng"
          value={String(summary.outOfStockCount)}
          hint="Không bán được cho tới khi nhập"
          tone={summary.outOfStockCount > 0 ? "danger" : "default"}
        />
        {isManager && summary.totalStockValue != null && (
          <SummaryCard
            icon={<Wallet className="h-5 w-5" />}
            label="Giá trị tồn kho"
            value={formatCurrency(summary.totalStockValue)}
            hint="Tính theo giá vốn"
          />
        )}
      </div>

      {/* -------------------------------- Bộ lọc ------------------------------- */}
      <form className="mb-4 flex flex-wrap items-center gap-3">
        <input
          name="keyword"
          defaultValue={keyword ?? ""}
          placeholder="Tìm theo tên hoặc mã sản phẩm..."
          className="min-w-[16rem] flex-1 rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900"
        />
        <label className="flex items-center gap-2 text-sm text-navy-700">
          <input type="checkbox" name="low" value="1" defaultChecked={lowStockOnly} className="h-4 w-4" />
          Chỉ hàng sắp hết
        </label>
        <button
          type="submit"
          className="rounded-lg bg-navy-900 px-4 py-2 text-sm font-medium text-white hover:bg-navy-800"
        >
          Lọc
        </button>
        {(keyword || lowStockOnly) && (
          <Link href="/admin/inventory" className="text-sm text-navy-500 hover:underline">
            Xoá lọc
          </Link>
        )}
      </form>

      {/* -------------------------------- Bảng --------------------------------- */}
      {result.items.length === 0 ? (
        <p className="rounded-xl border border-dashed border-navy-200 py-20 text-center text-navy-500">
          Không có mặt hàng nào khớp điều kiện lọc.
        </p>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
          <table className="w-full text-sm">
            <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
              <tr>
                <th className="px-4 py-3">Sản phẩm</th>
                <th className="px-4 py-3">Danh mục</th>
                <th className="px-4 py-3 text-right">Tồn</th>
                <th className="px-4 py-3 text-right">Giá bán</th>
                {isManager && <th className="px-4 py-3 text-right">Giá vốn</th>}
                {isManager && <th className="px-4 py-3 text-right">Giá trị tồn</th>}
                <th className="px-4 py-3">Trạng thái</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-navy-100">
              {result.items.map((item) => {
                const level = LEVEL_STYLES[item.stockLevel];
                return (
                  <tr key={item.id}>
                    <td className="px-4 py-3">
                      <p className="font-medium text-navy-900">{item.name}</p>
                      {item.sku && <p className="mt-0.5 font-mono text-xs text-navy-400">{item.sku}</p>}
                    </td>
                    <td className="px-4 py-3 text-navy-600">{item.categoryName ?? "—"}</td>
                    <td className="px-4 py-3 text-right font-semibold text-navy-900">
                      {item.stockQuantity} <span className="font-normal text-navy-400">{item.unit}</span>
                    </td>
                    <td className="px-4 py-3 text-right text-navy-700">
                      {formatCurrency(item.salePrice ?? item.price)}
                    </td>
                    {isManager && (
                      <td className="px-4 py-3 text-right text-navy-600">
                        {item.costPrice != null ? formatCurrency(item.costPrice) : "—"}
                      </td>
                    )}
                    {isManager && (
                      <td className="px-4 py-3 text-right font-medium text-navy-800">
                        {item.stockValue != null ? formatCurrency(item.stockValue) : "—"}
                      </td>
                    )}
                    <td className="px-4 py-3">
                      {isManager && (
                        <div className="mb-2">
                          <InventoryActions token={session.accessToken} productId={item.id}
                            stockQuantity={item.stockQuantity} minStockQuantity={item.minStockQuantity} />
                        </div>
                      )}
                      <span className={`rounded-full px-2 py-1 text-xs font-medium ${level.className}`}>
                        {level.label}
                      </span>
                      {!item.isActive && (
                        <span className="ml-1 rounded-full bg-navy-100 px-2 py-1 text-xs text-navy-600">
                          Ngừng bán
                        </span>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
      {isManager && stocktakes && (
        <StocktakePanel token={session.accessToken} products={result.items} stocktakes={stocktakes.items} />
      )}
    </div>
  );
}

function SummaryCard({
  icon,
  label,
  value,
  hint,
  tone = "default",
}: {
  icon: React.ReactNode;
  label: string;
  value: string;
  hint: string;
  tone?: "default" | "warning" | "danger";
}) {
  const toneClass =
    tone === "danger"
      ? "bg-red-50 text-red-600"
      : tone === "warning"
        ? "bg-amber-50 text-amber-600"
        : "bg-navy-50 text-navy-600";

  return (
    <div className="rounded-xl border border-navy-100 bg-white p-4">
      <div className="flex items-center gap-3">
        <span className={`flex h-10 w-10 items-center justify-center rounded-lg ${toneClass}`}>{icon}</span>
        <div className="min-w-0">
          <p className="text-xs text-navy-500">{label}</p>
          <p className="truncate text-lg font-bold text-navy-900">{value}</p>
        </div>
      </div>
      <p className="mt-2 text-xs text-navy-400">{hint}</p>
    </div>
  );
}
