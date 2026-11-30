import Link from "next/link";
import type { Metadata } from "next";
import { Plus } from "lucide-react";
import { auth } from "@/auth";
import { getAdminOrders } from "@/lib/admin";
import { formatCurrency, formatDate, cn } from "@/lib/utils";
import { OrderStatusBadge, PaymentStatusBadge } from "@/components/order/OrderStatusBadge";
import DeleteButton from "@/components/admin/DeleteButton";
import OrderStatusUpdater from "@/components/admin/OrderStatusUpdater";
import Button from "@/components/ui/Button";
import type { OrderChannel, OrderStatus } from "@/types";
import type { SearchParams } from "@/lib/queryString";
import { ExportOrdersButton } from "@/components/admin/ExportOrdersButton";

export const metadata: Metadata = { title: "Quản lý đơn hàng" };

const ORDER_STATUSES: OrderStatus[] = ["PENDING", "PROCESSING", "SHIPPING", "COMPLETED", "CANCELLED"];
const ORDER_CHANNELS: OrderChannel[] = ["ONLINE", "POS"];

const STATUS_TABS: { value?: OrderStatus; label: string }[] = [
  { value: undefined, label: "Tất cả" },
  { value: "PENDING", label: "Chờ xử lý" },
  { value: "PROCESSING", label: "Đang xử lý" },
  { value: "SHIPPING", label: "Đang giao" },
  { value: "COMPLETED", label: "Hoàn thành" },
  { value: "CANCELLED", label: "Đã hủy" },
];

const CHANNEL_TABS: { value?: OrderChannel; label: string }[] = [
  { value: undefined, label: "Mọi kênh" },
  { value: "POS", label: "Bán tại quầy" },
  { value: "ONLINE", label: "Đặt trên website" },
];

interface AdminOrdersPageProps {
  searchParams: Promise<SearchParams>;
}

export default async function AdminOrdersPage({ searchParams }: AdminOrdersPageProps) {
  const sp = await searchParams;
  const status = typeof sp.status === "string" && ORDER_STATUSES.includes(sp.status as OrderStatus)
    ? sp.status as OrderStatus
    : undefined;
  const channel = typeof sp.channel === "string" && ORDER_CHANNELS.includes(sp.channel as OrderChannel)
    ? sp.channel as OrderChannel
    : undefined;

  const session = await auth();
  if (!session?.accessToken) return null;

  const result = await getAdminOrders(session.accessToken, status, 0, 50, channel);

  /** Giữ nguyên bộ lọc kia khi bấm đổi một bộ lọc. */
  function hrefWith(patch: { status?: OrderStatus; channel?: OrderChannel }): string {
    const params = new URLSearchParams();
    const nextStatus = "status" in patch ? patch.status : status;
    const nextChannel = "channel" in patch ? patch.channel : channel;
    if (nextStatus) params.set("status", nextStatus);
    if (nextChannel) params.set("channel", nextChannel);
    const qs = params.toString();
    return qs ? `/admin/orders?${qs}` : "/admin/orders";
  }

  return (
    <div>
      <div className="mb-6 flex items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Quản lý đơn hàng ({result.totalItems})</h1>
          <p className="mt-1 text-sm text-navy-500">
            Gồm cả đơn khách đặt trên website và hoá đơn bán trực tiếp tại quầy.
          </p>
        </div>
        {session.user.role === "STAFF" && (
          <Link href="/admin/pos">
            <Button variant="gold">
              <Plus className="h-4 w-4" /> Bán hàng tại quầy
            </Button>
          </Link>
        )}
        {session.user.role === "MANAGER" && <ExportOrdersButton token={session.accessToken} />}
      </div>

      <div className="mb-3 flex flex-wrap gap-2">
        {STATUS_TABS.map((tab) => (
          <Link
            key={tab.label}
            href={hrefWith({ status: tab.value })}
            className={cn(
              "rounded-full px-3 py-1.5 text-xs font-medium",
              status === tab.value || (!status && !tab.value)
                ? "bg-navy-900 text-white"
                : "border border-navy-200 bg-white text-navy-600 hover:bg-navy-50"
            )}
          >
            {tab.label}
          </Link>
        ))}
      </div>

      <div className="mb-4 flex flex-wrap gap-2">
        {CHANNEL_TABS.map((tab) => (
          <Link
            key={tab.label}
            href={hrefWith({ channel: tab.value })}
            className={cn(
              "rounded-full px-3 py-1.5 text-xs font-medium",
              channel === tab.value || (!channel && !tab.value)
                ? "bg-gold-500 text-navy-900"
                : "border border-navy-200 bg-white text-navy-600 hover:bg-navy-50"
            )}
          >
            {tab.label}
          </Link>
        ))}
      </div>

      <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
        <table className="w-full text-sm">
          <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
            <tr>
              <th className="px-4 py-3">Mã đơn</th>
              <th className="px-4 py-3">Kênh</th>
              <th className="px-4 py-3">Khách hàng</th>
              <th className="px-4 py-3">Ngày đặt</th>
              <th className="px-4 py-3">Tổng tiền</th>
              <th className="px-4 py-3">Trạng thái</th>
              <th className="px-4 py-3">Thanh toán</th>
              <th className="px-4 py-3 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-navy-100">
            {result.items.map((order) => (
              <tr key={order.id} className="hover:bg-navy-50/40">
                <td className="px-4 py-3">
                  <Link
                    href={`/admin/orders/${order.id}`}
                    className="font-medium text-navy-900 hover:underline"
                  >
                    {order.orderCode}
                  </Link>
                </td>
                <td className="px-4 py-3">
                  {order.channel === "POS" ? (
                    <span className="rounded-full bg-gold-100 px-2 py-1 text-xs font-medium text-gold-800">
                      Tại quầy
                    </span>
                  ) : (
                    <span className="rounded-full bg-navy-100 px-2 py-1 text-xs font-medium text-navy-600">
                      Website
                    </span>
                  )}
                </td>
                <td className="px-4 py-3 text-navy-600">
                  {order.shippingName}
                  {order.createdByName && (
                    <p className="mt-0.5 text-xs text-navy-400">NV: {order.createdByName}</p>
                  )}
                </td>
                <td className="px-4 py-3 text-navy-500">{formatDate(order.createdAt)}</td>
                <td className="px-4 py-3 font-semibold text-navy-900">{formatCurrency(order.total)}</td>
                <td className="px-4 py-3">
                  <OrderStatusBadge status={order.status} />
                </td>
                <td className="px-4 py-3">
                  <PaymentStatusBadge status={order.paymentStatus} />
                </td>
                <td className="px-4 py-3">
                  <div className="flex items-center justify-end gap-2">
                    {order.channel === "ONLINE" && order.status !== "CANCELLED" && (
                      <OrderStatusUpdater order={order} compact />
                    )}
                    {/* Chỉ đơn đã huỷ mới xoá được — máy chủ cũng chặn như vậy. */}
                    {order.status === "CANCELLED" && (
                      <DeleteButton
                        resource="orders"
                        id={order.id}
                        confirmMessage={`Xoá hẳn hoá đơn ${order.orderCode} khỏi hệ thống?`}
                      />
                    )}
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {result.items.length === 0 && (
          <div className="px-4 py-16 text-center text-navy-400">Không có đơn hàng nào.</div>
        )}
      </div>
    </div>
  );
}
