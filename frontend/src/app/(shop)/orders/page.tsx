import Link from "next/link";
import type { Metadata } from "next";
import { PackageSearch } from "lucide-react";
import { auth } from "@/auth";
import { getMyOrders } from "@/lib/orders";
import { formatCurrency, formatDate } from "@/lib/utils";
import { OrderStatusBadge, PaymentStatusBadge } from "@/components/order/OrderStatusBadge";

export const metadata: Metadata = { title: "Đơn hàng của tôi" };

export default async function OrdersPage() {
  const session = await auth();
  if (!session?.accessToken) {
    return null;
  }

  const result = await getMyOrders(session.accessToken, 0, 20);

  return (
    <div className="mx-auto max-w-4xl px-4 py-6 sm:px-6 lg:px-8">
      <h1 className="mb-6 text-xl font-bold text-navy-900">Đơn hàng của tôi</h1>

      {result.items.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-xl border border-dashed border-navy-200 py-20 text-center">
          <PackageSearch className="h-12 w-12 text-navy-200" />
          <p className="text-navy-500">Bạn chưa có đơn hàng nào.</p>
          <Link href="/products" className="text-sm font-medium text-navy-900 hover:underline">
            Bắt đầu mua sắm
          </Link>
        </div>
      ) : (
        <div className="space-y-4">
          {result.items.map((order) => (
            <Link
              key={order.id}
              href={`/orders/${order.id}`}
              className="block rounded-xl border border-navy-100 p-4 transition-shadow hover:shadow-md"
            >
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <p className="text-sm font-semibold text-navy-900">{order.orderCode}</p>
                  <p className="text-xs text-navy-500">{formatDate(order.createdAt)}</p>
                </div>
                <div className="flex items-center gap-2">
                  <OrderStatusBadge status={order.status} />
                  <PaymentStatusBadge status={order.paymentStatus} />
                </div>
              </div>
              <div className="mt-3 flex items-center justify-between border-t border-navy-100 pt-3 text-sm">
                <span className="text-navy-500">{order.items.length} sản phẩm</span>
                <span className="font-semibold text-gold-600">{formatCurrency(order.total)}</span>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
