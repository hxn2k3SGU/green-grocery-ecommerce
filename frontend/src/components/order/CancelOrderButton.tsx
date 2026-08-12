"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useSession } from "next-auth/react";
import Button from "@/components/ui/Button";
import { cancelMyOrder } from "@/lib/orders";
import type { Order } from "@/types";

export default function CancelOrderButton({ order }: { order: Order }) {
  const { data: session } = useSession();
  const router = useRouter();
  const [open, setOpen] = useState(false);
  const [reason, setReason] = useState("");
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);

  if (order.status !== "PENDING" && order.status !== "PROCESSING") return null;

  async function submit() {
    if (!session?.accessToken) return;
    const refund = order.paymentMethod === "VNPAY" && order.paymentStatus === "PAID";
    const message = refund
      ? "Đơn đã thanh toán. Hủy đơn sẽ tạo yêu cầu chờ hoàn tiền. Bạn có chắc chắn?"
      : "Hủy đơn sẽ hoàn hàng về kho và không thể mở lại. Bạn có chắc chắn?";
    if (!window.confirm(message)) return;
    setSaving(true);
    setError(null);
    try {
      await cancelMyOrder(order.id, reason, session.accessToken);
      setOpen(false);
      router.refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Không thể hủy đơn hàng");
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="mt-4 border-t border-navy-100 pt-4">
      {!open ? (
        <Button variant="danger" size="sm" onClick={() => setOpen(true)}>Hủy đơn hàng</Button>
      ) : (
        <div className="space-y-2">
          <label htmlFor={`cancel-reason-${order.id}`} className="block text-sm font-medium text-navy-800">Lý do hủy (không bắt buộc)</label>
          <textarea
            id={`cancel-reason-${order.id}`}
            value={reason}
            maxLength={500}
            rows={3}
            onChange={(event) => setReason(event.target.value)}
            className="w-full rounded-lg border border-navy-200 px-3 py-2 text-sm focus:border-navy-400 focus:outline-none"
            placeholder="Cho cửa hàng biết lý do bạn muốn hủy..."
          />
          <div className="flex gap-2">
            <Button variant="danger" size="sm" isLoading={saving} onClick={submit}>Xác nhận hủy</Button>
            <Button variant="outline" size="sm" disabled={saving} onClick={() => setOpen(false)}>Đóng</Button>
          </div>
          {error && <p className="text-xs text-red-600">{error}</p>}
        </div>
      )}
    </div>
  );
}
