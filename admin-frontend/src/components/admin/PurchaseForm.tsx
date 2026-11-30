"use client";

import { useRouter } from "next/navigation";
import { useMemo, useState } from "react";
import { useSession } from "next-auth/react";
import { AlertCircle, Plus, Trash2 } from "lucide-react";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { createPurchase } from "@/lib/backoffice";
import { formatCurrency } from "@/lib/utils";
import type { AdminProduct, Supplier } from "@/types";

interface DraftLine {
  key: number;
  productId: string;
  quantity: string;
  unitCost: string;
}

const INPUT_CLASS =
  "w-full rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900";

let nextKey = 1;
function blankLine(): DraftLine {
  return { key: nextKey++, productId: "", quantity: "1", unitCost: "" };
}

/**
 * Lập phiếu nhập hàng.
 *
 * <p>Phiếu tạo ra ở trạng thái NHÁP — chưa đụng gì tới tồn kho. Hàng chỉ vào kho
 * khi bấm "Nhận hàng" ở trang chi tiết, để tránh cộng nhầm lúc còn đang soạn dở.
 */
export default function PurchaseForm({
  suppliers,
  products,
}: {
  suppliers: Supplier[];
  products: AdminProduct[];
}) {
  const router = useRouter();
  const { data: session } = useSession();

  const [supplierId, setSupplierId] = useState("");
  const [note, setNote] = useState("");
  const [lines, setLines] = useState<DraftLine[]>([blankLine()]);
  const [formError, setFormError] = useState<string | null>(null);
  const [isSaving, setIsSaving] = useState(false);

  const productMap = useMemo(() => new Map(products.map((p) => [String(p.id), p])), [products]);

  const total = lines.reduce(
    (sum, line) => sum + (Number(line.quantity) || 0) * (Number(line.unitCost) || 0),
    0
  );

  function updateLine(key: number, patch: Partial<DraftLine>) {
    setLines((prev) => prev.map((line) => (line.key === key ? { ...line, ...patch } : line)));
  }

  /** Chọn sản phẩm thì gợi ý sẵn giá nhập = giá vốn đang có, quản lý chỉ cần sửa nếu khác. */
  function handleProductChange(key: number, productId: string) {
    const product = productMap.get(productId);
    const suggested = product?.costPrice ? String(product.costPrice) : "";
    updateLine(key, { productId, unitCost: suggested });
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setFormError(null);

    if (!session?.accessToken) {
      setFormError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
      return;
    }
    if (!supplierId) {
      setFormError("Vui lòng chọn nhà cung cấp");
      return;
    }

    const items = lines
      .filter((line) => line.productId && Number(line.quantity) > 0)
      .map((line) => ({
        productId: Number(line.productId),
        quantity: Number(line.quantity),
        unitCost: Number(line.unitCost) || 0,
      }));

    if (items.length === 0) {
      setFormError("Phiếu nhập phải có ít nhất một sản phẩm với số lượng lớn hơn 0");
      return;
    }

    // Cùng một sản phẩm khai hai dòng sẽ làm giá vốn bình quân tính sai, chặn từ đây.
    const uniqueIds = new Set(items.map((item) => item.productId));
    if (uniqueIds.size !== items.length) {
      setFormError("Một sản phẩm chỉ được khai trên một dòng — hãy gộp số lượng lại");
      return;
    }

    setIsSaving(true);
    try {
      const created = await createPurchase(
        { supplierId: Number(supplierId), note: note.trim() || undefined, items },
        session.accessToken
      );
      router.push(`/admin/purchases/${created.id}`);
      router.refresh();
    } catch (err) {
      setFormError(err instanceof ApiError ? err.message : "Lưu thất bại, vui lòng thử lại");
      setIsSaving(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="max-w-4xl space-y-5">
      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-navy-900">Thông tin phiếu</h2>
        <div className="grid gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="supplier" className="mb-1.5 block text-sm font-medium text-navy-800">
              Nhà cung cấp
            </label>
            <select
              id="supplier"
              value={supplierId}
              onChange={(e) => setSupplierId(e.target.value)}
              className={INPUT_CLASS}
            >
              <option value="">— Chọn nhà cung cấp —</option>
              {suppliers.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="note" className="mb-1.5 block text-sm font-medium text-navy-800">
              Ghi chú
            </label>
            <input
              id="note"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              placeholder="Số hoá đơn, đợt giao..."
              className={INPUT_CLASS}
            />
          </div>
        </div>
      </div>

      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <div className="mb-4 flex items-center justify-between">
          <h2 className="text-sm font-semibold text-navy-900">Danh sách hàng nhập</h2>
          <button
            type="button"
            onClick={() => setLines((prev) => [...prev, blankLine()])}
            className="inline-flex items-center gap-1 rounded-lg border border-navy-200 px-3 py-1.5 text-sm font-medium text-navy-700 hover:bg-navy-50"
          >
            <Plus className="h-4 w-4" /> Thêm dòng
          </button>
        </div>

        <div className="space-y-3">
          {lines.map((line) => {
            const product = productMap.get(line.productId);
            const lineTotal = (Number(line.quantity) || 0) * (Number(line.unitCost) || 0);

            return (
              <div key={line.key} className="grid gap-2 sm:grid-cols-[1fr_6rem_9rem_8rem_2.5rem]">
                <select
                  value={line.productId}
                  onChange={(e) => handleProductChange(line.key, e.target.value)}
                  className={INPUT_CLASS}
                  aria-label="Sản phẩm"
                >
                  <option value="">— Chọn sản phẩm —</option>
                  {products.map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.name}
                    </option>
                  ))}
                </select>

                <input
                  type="number"
                  min={1}
                  value={line.quantity}
                  onChange={(e) => updateLine(line.key, { quantity: e.target.value })}
                  className={`${INPUT_CLASS} text-right`}
                  aria-label="Số lượng"
                  placeholder="SL"
                />

                <input
                  type="number"
                  min={0}
                  step={500}
                  value={line.unitCost}
                  onChange={(e) => updateLine(line.key, { unitCost: e.target.value })}
                  className={`${INPUT_CLASS} text-right`}
                  aria-label="Giá nhập"
                  placeholder="Giá nhập"
                />

                <div className="flex items-center justify-end px-1 text-sm font-medium text-navy-800">
                  {lineTotal > 0 ? formatCurrency(lineTotal) : "—"}
                </div>

                <button
                  type="button"
                  onClick={() => setLines((prev) => prev.filter((l) => l.key !== line.key))}
                  disabled={lines.length === 1}
                  aria-label="Xoá dòng"
                  className="flex items-center justify-center rounded-lg p-2 text-navy-400 hover:bg-red-50 hover:text-red-600 disabled:opacity-30"
                >
                  <Trash2 className="h-4 w-4" />
                </button>

                {product && (
                  <p className="text-xs text-navy-400 sm:col-span-5 sm:-mt-1">
                    Tồn hiện tại: {product.stockQuantity} {product.unit}
                    {product.costPrice != null && ` · Giá vốn đang là ${formatCurrency(product.costPrice)}`}
                  </p>
                )}
              </div>
            );
          })}
        </div>

        <div className="mt-5 flex items-center justify-between border-t border-navy-100 pt-4">
          <span className="font-medium text-navy-600">Tổng tiền hàng</span>
          <span className="text-xl font-bold text-navy-900">{formatCurrency(total)}</span>
        </div>
      </div>

      {formError && (
        <div className="flex items-start gap-2 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <p>{formError}</p>
        </div>
      )}

      <div className="flex gap-3">
        <Button type="submit" variant="gold" isLoading={isSaving}>
          Lưu phiếu nháp
        </Button>
        <Button type="button" variant="outline" onClick={() => router.back()}>
          Huỷ
        </Button>
      </div>

      <p className="text-xs text-navy-400">
        Phiếu lưu ở trạng thái Nháp, chưa cộng vào kho. Bấm &ldquo;Nhận hàng&rdquo; ở trang chi tiết
        khi hàng về thực tế — lúc đó tồn kho mới tăng và giá vốn mới được tính lại.
      </p>
    </form>
  );
}
