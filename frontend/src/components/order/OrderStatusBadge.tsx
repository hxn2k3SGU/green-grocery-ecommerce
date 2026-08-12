import { cn } from "@/lib/utils";
import type { OrderStatus, PaymentStatus } from "@/types";

const STATUS_LABEL: Record<OrderStatus, string> = {
  PENDING: "Chờ xử lý",
  PROCESSING: "Đang xử lý",
  SHIPPING: "Đang giao",
  COMPLETED: "Hoàn thành",
  CANCELLED: "Đã hủy",
};

const STATUS_CLASS: Record<OrderStatus, string> = {
  PENDING: "bg-navy-100 text-navy-700",
  PROCESSING: "bg-blue-100 text-blue-700",
  SHIPPING: "bg-gold-100 text-gold-700",
  COMPLETED: "bg-green-100 text-green-700",
  CANCELLED: "bg-red-100 text-red-700",
};

export function OrderStatusBadge({ status }: { status: OrderStatus }) {
  return (
    <span className={cn("inline-flex rounded-full px-2.5 py-1 text-xs font-medium", STATUS_CLASS[status])}>
      {STATUS_LABEL[status]}
    </span>
  );
}

const PAYMENT_STATUS_LABEL: Partial<Record<PaymentStatus, string>> = {
  UNPAID: "Chưa thanh toán",
  PAID: "Đã thanh toán",
  FAILED: "Thanh toán thất bại",
};

const PAYMENT_STATUS_CLASS: Partial<Record<PaymentStatus, string>> = {
  UNPAID: "bg-navy-100 text-navy-700",
  PAID: "bg-green-100 text-green-700",
  FAILED: "bg-red-100 text-red-700",
};

Object.assign(PAYMENT_STATUS_LABEL, {
  EXPIRED: "Hết hạn thanh toán",
  REFUND_PENDING: "Chờ hoàn tiền",
});
Object.assign(PAYMENT_STATUS_CLASS, {
  EXPIRED: "bg-amber-100 text-amber-700",
  REFUND_PENDING: "bg-purple-100 text-purple-700",
});

Object.assign(PAYMENT_STATUS_LABEL, { REFUNDED: "Đã hoàn tiền" });
Object.assign(PAYMENT_STATUS_CLASS, { REFUNDED: "bg-green-100 text-green-700" });

export function PaymentStatusBadge({ status }: { status: PaymentStatus }) {
  return (
    <span className={cn("inline-flex rounded-full px-2.5 py-1 text-xs font-medium", PAYMENT_STATUS_CLASS[status])}>
      {PAYMENT_STATUS_LABEL[status]}
    </span>
  );
}
