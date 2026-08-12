"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useSession } from "next-auth/react";
import { updateOrderStatus } from "@/lib/admin";
import Button from "@/components/ui/Button";
import type { Order, OrderStatus } from "@/types";

const STATUS_OPTIONS: { value: OrderStatus; label: string }[] = [
  { value: "PENDING", label: "Chờ xử lý" },
  { value: "PROCESSING", label: "Đang xử lý" },
  { value: "SHIPPING", label: "Đang giao" },
  { value: "COMPLETED", label: "Hoàn thành" },
  { value: "CANCELLED", label: "Đã hủy" },
];

const NEXT_STATUSES: Record<OrderStatus, OrderStatus[]> = {
  PENDING: ["PROCESSING", "CANCELLED"],
  PROCESSING: ["SHIPPING", "CANCELLED"],
  SHIPPING: ["COMPLETED"],
  COMPLETED: [],
  CANCELLED: [],
};

interface OrderStatusUpdaterProps {
  order: Order;
  compact?: boolean;
}

export default function OrderStatusUpdater({ order, compact = false }: OrderStatusUpdaterProps) {
  const { data: session } = useSession();
  const router = useRouter();
  const [status, setStatus] = useState<OrderStatus>(order.status);
  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const selectableStatuses = STATUS_OPTIONS.filter(({ value }) => {
    if (value === order.status) return true;
    if (!NEXT_STATUSES[order.status].includes(value)) return false;
    if (value === "CANCELLED" && order.paymentStatus === "PAID") return false;
    if (
      order.channel === "ONLINE" &&
      order.paymentMethod === "VNPAY" &&
      order.paymentStatus !== "PAID"
    ) {
      return value === "PENDING" || value === "CANCELLED";
    }
    return true;
  });

  async function handleSave() {
    if (!session?.accessToken || status === order.status) return;

    if (
      status === "CANCELLED" &&
      !window.confirm("Hủy đơn sẽ hoàn hàng về kho và không thể mở lại. Bạn có chắc chắn muốn tiếp tục?")
    ) {
      return;
    }

    setIsSaving(true);
    setError(null);
    try {
      await updateOrderStatus(order.id, status, session.accessToken);
      router.refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Cập nhật thất bại");
    } finally {
      setIsSaving(false);
    }
  }

  return (
    <div className={compact ? "min-w-56" : ""}>
      <div className="flex items-center gap-2">
        <label htmlFor={`order-status-${order.id}`} className="sr-only">
          Trạng thái đơn {order.orderCode}
        </label>
        <select
          id={`order-status-${order.id}`}
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as OrderStatus);
            setError(null);
          }}
          disabled={isSaving || order.status === "CANCELLED"}
          className={`rounded-lg border border-navy-200 text-sm focus:border-navy-400 focus:outline-none disabled:cursor-not-allowed disabled:bg-navy-50 ${
            compact ? "px-2 py-1.5" : "px-3 py-2"
          }`}
        >
          {selectableStatuses.map((opt) => (
            <option key={opt.value} value={opt.value}>{opt.label}</option>
          ))}
        </select>
        <Button
          size="sm"
          variant="gold"
          onClick={handleSave}
          isLoading={isSaving}
          disabled={status === order.status || order.status === "CANCELLED"}
        >
          {compact ? "Lưu" : "Cập nhật"}
        </Button>
      </div>
      {error && <p className="mt-1 text-xs text-red-600">{error}</p>}
    </div>
  );
}
