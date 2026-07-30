import type { Metadata } from "next";
import Link from "next/link";
import {
  Banknote,
  Package,
  PiggyBank,
  Receipt,
  ShoppingCart,
  TrendingUp,
  Users,
} from "lucide-react";
import { auth } from "@/auth";
import { getSalesStats } from "@/lib/backoffice";
import { formatCurrency, formatDateOnly } from "@/lib/utils";
import type { SalesStats } from "@/types";

export const metadata: Metadata = { title: "Thống kê doanh số" };

/** Các khoảng thời gian bấm nhanh, tính từ hôm nay. */
const QUICK_RANGES = [
  { label: "7 ngày", days: 6 },
  { label: "30 ngày", days: 29 },
  { label: "90 ngày", days: 89 },
];

function isoDaysAgo(days: number): string {
  const d = new Date();
  d.setDate(d.getDate() - days);
  return d.toISOString().slice(0, 10);
}

export default async function StatsPage({
  searchParams,
}: {
  searchParams: Promise<{ fromDate?: string; toDate?: string }>;
}) {
  const { fromDate, toDate } = await searchParams;
  const session = await auth();
  if (!session?.accessToken) return null;

  const stats = await getSalesStats(session.accessToken, fromDate, toDate);
  const today = new Date().toISOString().slice(0, 10);

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-xl font-bold text-navy-900">Thống kê doanh số &amp; lợi nhuận</h1>
        <p className="mt-1 text-sm text-navy-500">
          Từ {formatDateOnly(stats.fromDate)} đến {formatDateOnly(stats.toDate)} · Không tính đơn đã huỷ.
        </p>
      </div>

      {/* ------------------------------ Chọn kỳ ------------------------------ */}
      <div className="mb-6 flex flex-wrap items-end gap-3">
        <div className="flex gap-2">
          {QUICK_RANGES.map((range) => (
            <Link
              key={range.label}
              href={`/admin/stats?fromDate=${isoDaysAgo(range.days)}&toDate=${today}`}
              className="rounded-lg bg-white px-3 py-2 text-sm font-medium text-navy-600 hover:bg-navy-50"
            >
              {range.label}
            </Link>
          ))}
        </div>

        <form className="flex flex-wrap items-end gap-2">
          <div>
            <label htmlFor="fromDate" className="mb-1 block text-xs font-medium text-navy-600">
              Từ ngày
            </label>
            <input
              id="fromDate"
              type="date"
              name="fromDate"
              defaultValue={stats.fromDate}
              className="rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900"
            />
          </div>
          <div>
            <label htmlFor="toDate" className="mb-1 block text-xs font-medium text-navy-600">
              Đến ngày
            </label>
            <input
              id="toDate"
              type="date"
              name="toDate"
              defaultValue={stats.toDate}
              className="rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900"
            />
          </div>
          <button
            type="submit"
            className="rounded-lg bg-navy-900 px-4 py-2 text-sm font-medium text-white hover:bg-navy-800"
          >
            Xem
          </button>
        </form>
      </div>

      {/* ---------------------------- Doanh số ---------------------------- */}
      <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-navy-500">Doanh số</h2>
      <div className="mb-6 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          icon={<Banknote className="h-5 w-5" />}
          label="Doanh thu thuần"
          value={formatCurrency(stats.revenue)}
          hint="Tiền hàng đã trừ khuyến mãi, chưa gồm phí ship"
          tone="primary"
        />
        <StatCard
          icon={<ShoppingCart className="h-5 w-5" />}
          label="Số đơn"
          value={stats.orderCount.toLocaleString("vi-VN")}
          hint={`Trung bình ${formatCurrency(stats.averageOrderValue)}/đơn`}
        />
        <StatCard
          icon={<Package className="h-5 w-5" />}
          label="Số món đã bán"
          value={stats.unitCount.toLocaleString("vi-VN")}
          hint="Tổng số lượng trên mọi hoá đơn"
        />
        <StatCard
          icon={<Receipt className="h-5 w-5" />}
          label="Đã giảm giá"
          value={formatCurrency(stats.discountTotal)}
          hint="Tổng tiền khuyến mãi đã áp dụng"
        />
      </div>

      {/* ---------------------------- Tiền lời ---------------------------- */}
      <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-navy-500">Tiền lời</h2>
      <div className="mb-4 grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          icon={<Package className="h-5 w-5" />}
          label="Giá vốn hàng bán"
          value={formatCurrency(stats.cogs)}
          hint="Giá nhập của đúng số hàng đã bán ra"
        />
        <StatCard
          icon={<TrendingUp className="h-5 w-5" />}
          label="Lợi nhuận gộp"
          value={formatCurrency(stats.grossProfit)}
          hint={`Biên lợi nhuận ${stats.grossMarginPercent}%`}
          tone={stats.grossProfit >= 0 ? "success" : "danger"}
        />
        <StatCard
          icon={<Users className="h-5 w-5" />}
          label="Quỹ lương đã chi"
          value={formatCurrency(stats.salaryCost)}
          hint="Chỉ tính bảng lương đã đánh dấu đã trả"
        />
        <StatCard
          icon={<PiggyBank className="h-5 w-5" />}
          label="Lợi nhuận ròng"
          value={formatCurrency(stats.netProfit)}
          hint="Lợi nhuận gộp trừ quỹ lương"
          tone={stats.netProfit >= 0 ? "success" : "danger"}
        />
      </div>

      <div className="mb-8 rounded-xl border border-navy-100 bg-navy-50/50 p-4 text-sm text-navy-600">
        <p>
          <span className="font-medium text-navy-800">Tiền hàng đã nhập trong kỳ:</span>{" "}
          {formatCurrency(stats.purchaseCost)}. Con số này là dòng tiền chi ra, KHÔNG trừ vào lợi
          nhuận — hàng nhập về còn nằm trong kho, chỉ trở thành chi phí khi được bán ra (lúc đó nó
          nằm ở mục &ldquo;Giá vốn hàng bán&rdquo;).
        </p>
      </div>

      {/* --------------------------- Biểu đồ ngày --------------------------- */}
      <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-navy-500">
        Doanh thu theo ngày
      </h2>
      <div className="mb-8 rounded-xl border border-navy-100 bg-white p-5">
        <RevenueChart daily={stats.daily} />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        {/* ------------------------- Theo kênh bán ------------------------- */}
        <section>
          <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-navy-500">
            Theo kênh bán
          </h2>
          <div className="overflow-hidden rounded-xl border border-navy-100 bg-white">
            {stats.byChannel.length === 0 ? (
              <p className="px-4 py-10 text-center text-sm text-navy-400">Chưa có dữ liệu.</p>
            ) : (
              <table className="w-full text-sm">
                <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
                  <tr>
                    <th className="px-4 py-3">Kênh</th>
                    <th className="px-4 py-3 text-right">Số đơn</th>
                    <th className="px-4 py-3 text-right">Doanh thu</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-navy-100">
                  {stats.byChannel.map((c) => (
                    <tr key={c.channel}>
                      <td className="px-4 py-3 font-medium text-navy-900">
                        {c.channel === "POS" ? "Bán tại quầy" : "Đặt trên website"}
                      </td>
                      <td className="px-4 py-3 text-right text-navy-700">{c.orderCount}</td>
                      <td className="px-4 py-3 text-right font-semibold text-navy-900">
                        {formatCurrency(c.revenue)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </section>

        {/* ------------------------ Sản phẩm bán chạy ------------------------ */}
        <section>
          <h2 className="mb-3 text-sm font-semibold uppercase tracking-wide text-navy-500">
            10 sản phẩm bán chạy nhất
          </h2>
          <div className="overflow-hidden rounded-xl border border-navy-100 bg-white">
            {stats.topProducts.length === 0 ? (
              <p className="px-4 py-10 text-center text-sm text-navy-400">Chưa có dữ liệu.</p>
            ) : (
              <table className="w-full text-sm">
                <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
                  <tr>
                    <th className="px-4 py-3">Sản phẩm</th>
                    <th className="px-4 py-3 text-right">SL</th>
                    <th className="px-4 py-3 text-right">Doanh thu</th>
                    <th className="px-4 py-3 text-right">Lãi</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-navy-100">
                  {stats.topProducts.map((p) => (
                    <tr key={p.productName}>
                      <td className="max-w-[14rem] px-4 py-3">
                        <span className="line-clamp-1 font-medium text-navy-900">{p.productName}</span>
                      </td>
                      <td className="px-4 py-3 text-right text-navy-700">{p.quantity}</td>
                      <td className="px-4 py-3 text-right text-navy-800">{formatCurrency(p.revenue)}</td>
                      <td
                        className={`px-4 py-3 text-right font-medium ${
                          p.profit >= 0 ? "text-green-700" : "text-red-600"
                        }`}
                      >
                        {formatCurrency(p.profit)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </section>
      </div>
    </div>
  );
}

/**
 * Biểu đồ cột thuần CSS — không kéo thêm thư viện đồ thị chỉ để vẽ mấy cái cột.
 * Chiều cao cột tính theo tỉ lệ với ngày doanh thu cao nhất trong kỳ.
 */
function RevenueChart({ daily }: { daily: SalesStats["daily"] }) {
  if (daily.length === 0) {
    return <p className="py-12 text-center text-sm text-navy-400">Chưa có đơn hàng nào trong kỳ này.</p>;
  }

  const max = Math.max(...daily.map((d) => d.revenue), 1);

  return (
    <div>
      {/* justify-start + max-w giữ cho cột không kéo giãn hết bề ngang khi kỳ chỉ có vài ngày. */}
      <div className="flex h-56 items-end justify-start gap-1 overflow-x-auto pb-2">
        {daily.map((d) => {
          const heightPercent = Math.max((d.revenue / max) * 100, 2);
          return (
            <div
              key={d.date}
              className="group relative flex min-w-[10px] max-w-[3rem] flex-1 flex-col justify-end"
              style={{ height: "100%" }}
            >
              <div
                className="rounded-t bg-navy-800 transition-colors group-hover:bg-gold-500"
                style={{ height: `${heightPercent}%` }}
              />
              {/* Chú giải hiện khi rê chuột — tránh nhồi chữ vào biểu đồ khi có 90 cột. */}
              <div className="pointer-events-none absolute bottom-full left-1/2 z-10 mb-1 hidden -translate-x-1/2 whitespace-nowrap rounded-lg bg-navy-900 px-2.5 py-1.5 text-xs text-white group-hover:block">
                <p className="font-semibold">{formatDateOnly(d.date)}</p>
                <p>Doanh thu: {formatCurrency(d.revenue)}</p>
                <p>Lãi gộp: {formatCurrency(d.profit)}</p>
                <p>{d.orderCount} đơn</p>
              </div>
            </div>
          );
        })}
      </div>
      <div className="mt-2 flex justify-between border-t border-navy-100 pt-2 text-xs text-navy-400">
        <span>{formatDateOnly(daily[0].date)}</span>
        <span>Cao nhất: {formatCurrency(max)}</span>
        <span>{formatDateOnly(daily[daily.length - 1].date)}</span>
      </div>
    </div>
  );
}

function StatCard({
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
  tone?: "default" | "primary" | "success" | "danger";
}) {
  const toneClass = {
    default: "bg-navy-50 text-navy-600",
    primary: "bg-gold-100 text-gold-700",
    success: "bg-green-50 text-green-600",
    danger: "bg-red-50 text-red-600",
  }[tone];

  return (
    <div className="rounded-xl border border-navy-100 bg-white p-4">
      <div className="flex items-center gap-3">
        <span className={`flex h-10 w-10 shrink-0 items-center justify-center rounded-lg ${toneClass}`}>
          {icon}
        </span>
        <div className="min-w-0">
          <p className="text-xs text-navy-500">{label}</p>
          <p className="truncate text-lg font-bold text-navy-900">{value}</p>
        </div>
      </div>
      <p className="mt-2 text-xs text-navy-400">{hint}</p>
    </div>
  );
}
