import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { auth } from "@/auth";
import { getAdminOrderById, getOrderPayments, getOrderStatusHistory, getOrderRefunds, getAdminShipment } from "@/lib/admin";
import { ApiError } from "@/lib/api";
import { formatCurrency, formatDate } from "@/lib/utils";
import { OrderStatusBadge, PaymentStatusBadge } from "@/components/order/OrderStatusBadge";
import OrderStatusUpdater from "@/components/admin/OrderStatusUpdater";
import { OrderOperations } from "@/components/admin/OrderOperations";

export const metadata: Metadata = { title: "Chi tiết đơn hàng" };

interface AdminOrderDetailPageProps {
  params: Promise<{ id: string }>;
}

export default async function AdminOrderDetailPage({ params }: AdminOrderDetailPageProps) {
  const { id } = await params;
  const session = await auth();
  if (!session?.accessToken) return null;

  const order = await getAdminOrderById(id, session.accessToken).catch((error) => {
    if (error instanceof ApiError && error.status === 404) notFound();
    throw error;
  });
  const payments = order.paymentMethod === "VNPAY"
    ? await getOrderPayments(id, session.accessToken)
    : [];
  const history = await getOrderStatusHistory(id, session.accessToken);
  const [refunds, shipment] = await Promise.all([
    order.paymentMethod === "VNPAY" ? getOrderRefunds(id, session.accessToken) : Promise.resolve([]),
    order.channel === "ONLINE" ? getAdminShipment(id, session.accessToken).catch(() => null) : Promise.resolve(null),
  ]);

  return (
    <div className="max-w-3xl">
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Đơn hàng {order.orderCode}</h1>
          <p className="text-sm text-navy-500">Đặt lúc {formatDate(order.createdAt)}</p>
        </div>
        <div className="flex items-center gap-2">
          <OrderStatusBadge status={order.status} />
          <PaymentStatusBadge status={order.paymentStatus} />
        </div>
      </div>

      <div className="mb-6 rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-3 text-sm font-semibold text-navy-900">Cập nhật trạng thái</h2>
        <OrderStatusUpdater order={order} />
      </div>

      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-3 text-sm font-semibold text-navy-900">Sản phẩm</h2>
        <div className="divide-y divide-navy-100">
          {order.items.map((item) => (
            <div key={item.id} className="flex items-center justify-between gap-3 py-3">
              <div className="min-w-0 flex-1">
                <p className="line-clamp-1 text-sm font-medium text-navy-900">{item.productName}</p>
                <p className="text-xs text-navy-500">{formatCurrency(item.unitPrice)} x {item.quantity}</p>
              </div>
              <p className="shrink-0 text-sm font-semibold text-navy-900">{formatCurrency(item.lineTotal)}</p>
            </div>
          ))}
        </div>

        <div className="mt-3 space-y-2 border-t border-navy-100 pt-3 text-sm">
          <div className="flex justify-between text-navy-600">
            <span>Tạm tính</span>
            <span>{formatCurrency(order.subtotal)}</span>
          </div>
          {order.discountAmount > 0 && (
            <div className="flex justify-between font-medium text-green-700">
              <span>Giảm giá{order.couponCode ? ` (${order.couponCode})` : ""}</span>
              <span>-{formatCurrency(order.discountAmount)}</span>
            </div>
          )}
          <div className="flex justify-between text-navy-600">
            <span>Phí vận chuyển</span>
            <span>{order.shippingFee === 0 ? "Miễn phí" : formatCurrency(order.shippingFee)}</span>
          </div>
          <div className="flex justify-between border-t border-navy-100 pt-2 text-base font-semibold text-navy-900">
            <span>Tổng cộng</span>
            <span className="text-gold-600">{formatCurrency(order.total)}</span>
          </div>
        </div>
      </div>

      <div className="mt-6 grid gap-4 sm:grid-cols-2">
        <div className="rounded-xl border border-navy-100 bg-white p-5">
          <h2 className="mb-2 text-sm font-semibold text-navy-900">Thông tin giao hàng</h2>
          <p className="text-sm text-navy-700">{order.shippingName}</p>
          <p className="text-sm text-navy-700">{order.shippingPhone}</p>
          <p className="text-sm text-navy-700">{order.shippingAddress}</p>
          {order.note && <p className="mt-2 text-xs text-navy-500">Ghi chú: {order.note}</p>}
        </div>
        <div className="rounded-xl border border-navy-100 bg-white p-5">
          <h2 className="mb-2 text-sm font-semibold text-navy-900">Thanh toán</h2>
          <p className="text-sm text-navy-700">
            {order.paymentMethod === "VNPAY"
              ? "Thanh toán qua VNPay"
              : order.channel === "POS"
                ? "Tiền mặt tại quầy"
                : "Thanh toán khi nhận hàng (COD)"}
          </p>
          {payments.length > 0 && (
            <div className="mt-3 space-y-3 border-t border-navy-100 pt-3">
              {payments.map((payment) => (
                <div key={payment.id} className="text-xs text-navy-600">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-mono font-medium text-navy-900">
                      {payment.gatewayTransactionNo ?? "Không có mã giao dịch"}
                    </span>
                    <span className={payment.status === "SUCCESS" ? "font-semibold text-green-700" : "font-semibold text-red-600"}>
                      {payment.status === "SUCCESS" ? "Thành công" : "Thất bại"}
                    </span>
                  </div>
                  <p>{payment.bankCode ?? "Không rõ ngân hàng"} · {formatCurrency(payment.amount)}</p>
                  <p>{formatDate(payment.paidAt ?? payment.receivedAt)} · callback {payment.callbackCount} lần</p>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      <div className="mt-6 rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-navy-900">Lịch sử trạng thái</h2>
        <div className="space-y-4">
          {history.map((entry) => (
            <div key={entry.id} className="relative border-l-2 border-navy-100 pl-4 text-sm">
              <span className="absolute -left-[5px] top-1 h-2 w-2 rounded-full bg-gold-500" />
              <p className="font-medium text-navy-900">
                {entry.fromStatus ? `${entry.fromStatus} → ${entry.toStatus}` : entry.toStatus}
              </p>
              <p className="text-xs text-navy-500">
                {formatDate(entry.createdAt)} · {entry.actorName ?? entry.source}
              </p>
              {entry.note && <p className="mt-1 text-xs text-navy-600">{entry.note}</p>}
            </div>
          ))}
        </div>
      </div>
      <OrderOperations order={order} token={session.accessToken} role={session.user.role}
        shipment={shipment} refunds={refunds} />
    </div>
  );
}
