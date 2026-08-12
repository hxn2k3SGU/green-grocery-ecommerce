"use client";

import { useState } from "react";
import { AlertCircle, TicketPercent, X } from "lucide-react";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { validateCoupon } from "@/lib/coupons";
import { formatCurrency } from "@/lib/utils";
import type { ValidatedCoupon } from "@/types";

interface CouponInputProps {
  subtotal: number;
  items: { productId: number; quantity: number }[];
  accessToken?: string;
  applied: ValidatedCoupon | null;
  onApplied: (coupon: ValidatedCoupon | null) => void;
  disabled?: boolean;
}

export default function CouponInput({
  subtotal,
  items,
  accessToken,
  applied,
  onApplied,
  disabled,
}: CouponInputProps) {
  const [code, setCode] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [checking, setChecking] = useState(false);

  async function handleApply() {
    const trimmed = code.trim();
    if (!trimmed) {
      setError("Vui lòng nhập mã khuyến mãi");
      return;
    }
    if (!accessToken) {
      setError("Vui lòng đăng nhập lại để dùng mã");
      return;
    }

    setError(null);
    setChecking(true);
    try {
      const result = await validateCoupon({ code: trimmed, subtotal, items }, accessToken);
      onApplied(result);
      setCode("");
    } catch (e) {
      // Backend trả lý do cụ thể: hết hạn, hết lượt, chưa đạt đơn tối thiểu...
      setError(e instanceof ApiError ? e.message : "Không kiểm tra được mã, vui lòng thử lại");
      onApplied(null);
    } finally {
      setChecking(false);
    }
  }

  function handleRemove() {
    onApplied(null);
    setError(null);
  }

  if (applied) {
    return (
      <div className="rounded-lg border border-green-200 bg-green-50 px-3 py-3">
        <div className="flex items-start gap-2">
          <TicketPercent className="mt-0.5 h-4 w-4 shrink-0 text-green-600" />
          <div className="min-w-0 flex-1">
            <p className="text-sm font-semibold text-green-800">
              Đã áp dụng mã {applied.code}
            </p>
            {applied.description && (
              <p className="mt-0.5 text-xs text-green-700">{applied.description}</p>
            )}
            <p className="mt-1 text-xs font-medium text-green-800">
              Tiết kiệm {formatCurrency(applied.discountAmount)}
            </p>
          </div>
          <button
            type="button"
            onClick={handleRemove}
            aria-label="Bỏ mã khuyến mãi"
            className="shrink-0 rounded p-1 text-green-700 hover:bg-green-100"
          >
            <X className="h-4 w-4" />
          </button>
        </div>
      </div>
    );
  }

  return (
    <div>
      <div className="flex items-stretch gap-2">
        <input
          type="text"
          value={code}
          onChange={(e) => setCode(e.target.value.toUpperCase())}
          onKeyDown={(e) => {
            // Trong form thanh toán, Enter ở ô này phải áp mã chứ không được
            // vô tình gửi luôn cả đơn hàng.
            if (e.key === "Enter") {
              e.preventDefault();
              handleApply();
            }
          }}
          placeholder="Nhập mã khuyến mãi"
          disabled={disabled}
          className="w-full rounded-lg border border-navy-200 px-3 py-2 text-sm uppercase tracking-wide text-navy-900 placeholder:normal-case placeholder:tracking-normal placeholder:text-navy-400 focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100 disabled:bg-navy-50"
        />
        <Button
          type="button"
          variant="outline"
          size="md"
          onClick={handleApply}
          isLoading={checking}
          disabled={disabled}
          className="shrink-0"
        >
          Áp dụng
        </Button>
      </div>

      {error && (
        <p className="mt-2 flex items-start gap-1.5 text-xs text-red-600">
          <AlertCircle className="mt-0.5 h-3.5 w-3.5 shrink-0" />
          {error}
        </p>
      )}
    </div>
  );
}
