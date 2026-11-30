"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { useSession } from "next-auth/react";
import { AlertCircle, PackageCheck, Trash2, XCircle } from "lucide-react";
import Button from "@/components/ui/Button";
import { cancelPurchase, deletePurchase, receivePurchase } from "@/lib/backoffice";
import type { PurchaseOrder } from "@/types";

/**
 * Các thao tác trên một phiếu nhập. Chỉ hiện với phiếu còn ở trạng thái Nháp —
 * phiếu đã nhận hàng bị khoá vì tồn kho và giá vốn đã thay đổi theo nó, cho sửa
 * tiếp sẽ khiến hàng bị cộng hai lần.
 */
export default function PurchaseActions({ purchase }: { purchase: PurchaseOrder }) {
  const router = useRouter();
  const { data: session } = useSession();
  const token = session?.accessToken;

  const [busy, setBusy] = useState<"receive" | "cancel" | "delete" | null>(null);
  const [error, setError] = useState<string | null>(null);

  if (purchase.status !== "DRAFT") {
    return null;
  }

  async function run(action: "receive" | "cancel" | "delete") {
    if (!token) return;

    const confirmText = {
      receive: `Xác nhận đã nhận đủ hàng của phiếu ${purchase.code}?\n\nTồn kho sẽ tăng và giá vốn được tính lại. Sau bước này phiếu không sửa được nữa.`,
      cancel: `Huỷ phiếu nhập ${purchase.code}?`,
      delete: `Xoá hẳn phiếu nhập ${purchase.code}?`,
    }[action];

    if (!window.confirm(confirmText)) return;

    setBusy(action);
    setError(null);
    try {
      if (action === "receive") {
        await receivePurchase(purchase.id, token);
        router.refresh();
      } else if (action === "cancel") {
        await cancelPurchase(purchase.id, token);
        router.refresh();
      } else {
        await deletePurchase(purchase.id, token);
        router.push("/admin/purchases");
        router.refresh();
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : "Thao tác thất bại");
      setBusy(null);
    }
  }

  return (
    <div className="space-y-3">
      <div className="flex flex-wrap gap-2">
        <Button variant="gold" isLoading={busy === "receive"} onClick={() => run("receive")}>
          <PackageCheck className="h-4 w-4" /> Nhận hàng vào kho
        </Button>
        <Button variant="outline" isLoading={busy === "cancel"} onClick={() => run("cancel")}>
          <XCircle className="h-4 w-4" /> Huỷ phiếu
        </Button>
        <button
          onClick={() => run("delete")}
          disabled={busy !== null}
          className="inline-flex items-center gap-1.5 rounded-lg px-3 py-2 text-sm font-medium text-red-600 hover:bg-red-50 disabled:opacity-50"
        >
          <Trash2 className="h-4 w-4" /> Xoá
        </button>
      </div>

      {error && (
        <div className="flex items-start gap-2 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <p>{error}</p>
        </div>
      )}
    </div>
  );
}
