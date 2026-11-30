"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useSession } from "next-auth/react";
import {
  AlertCircle,
  Banknote,
  CheckCircle2,
  Landmark,
  Loader2,
  Minus,
  Plus,
  Search,
  ShoppingCart,
  Trash2,
} from "lucide-react";
import Button from "@/components/ui/Button";
import { createPosSale, searchPosProducts } from "@/lib/backoffice";
import { formatCurrency } from "@/lib/utils";
import type { Order, PaymentMethod, PosProduct } from "@/types";

interface CartLine {
  product: PosProduct;
  quantity: number;
}

/**
 * Màn hình bán hàng tại quầy.
 *
 * <p>Toàn bộ tiền hiển thị ở đây chỉ để nhân viên đối chiếu với khách. Số tiền
 * THẬT do máy chủ tự tính lại khi lưu hoá đơn — giá gửi lên từ trình duyệt không
 * được tin, nếu không chỉ cần sửa vài dòng JSON là bán được giá 0đ.
 */
export default function PosTerminal() {
  const { data: session } = useSession();
  const token = session?.accessToken;

  const [keyword, setKeyword] = useState("");
  const [products, setProducts] = useState<PosProduct[]>([]);
  const [isSearching, setIsSearching] = useState(false);

  const [cart, setCart] = useState<CartLine[]>([]);
  const [customerName, setCustomerName] = useState("");
  const [customerPhone, setCustomerPhone] = useState("");
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>("COD");

  const [isSaving, setIsSaving] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [lastOrder, setLastOrder] = useState<Order | null>(null);

  const searchRef = useRef<HTMLInputElement>(null);

  const loadProducts = useCallback(
    async (search: string) => {
      if (!token) return;
      setIsSearching(true);
      try {
        setProducts(await searchPosProducts(token, search));
      } catch {
        // Lỗi tìm kiếm không nên chặn cả màn hình bán hàng — giữ nguyên danh sách cũ.
      } finally {
        setIsSearching(false);
      }
    },
    [token]
  );

  // Chờ 300ms sau khi ngừng gõ mới gọi API, tránh bắn một request mỗi phím.
  useEffect(() => {
    const timer = setTimeout(() => loadProducts(keyword), 300);
    return () => clearTimeout(timer);
  }, [keyword, loadProducts]);

  const total = useMemo(
    () => cart.reduce((sum, line) => sum + line.product.price * line.quantity, 0),
    [cart]
  );
  const itemCount = useMemo(() => cart.reduce((sum, line) => sum + line.quantity, 0), [cart]);

  function addToCart(product: PosProduct) {
    setError(null);
    setLastOrder(null);
    setCart((prev) => {
      const existing = prev.find((line) => line.product.id === product.id);
      if (!existing) {
        return product.stockQuantity > 0 ? [...prev, { product, quantity: 1 }] : prev;
      }
      // Không cho vượt tồn kho ngay tại đây để nhân viên biết trước khi bấm thanh toán.
      if (existing.quantity >= product.stockQuantity) {
        setError(`"${product.name}" chỉ còn ${product.stockQuantity} ${product.unit}`);
        return prev;
      }
      return prev.map((line) =>
        line.product.id === product.id ? { ...line, quantity: line.quantity + 1 } : line
      );
    });
  }

  function changeQuantity(productId: number, delta: number) {
    setError(null);
    setCart((prev) =>
      prev.flatMap((line) => {
        if (line.product.id !== productId) return [line];
        const next = line.quantity + delta;
        if (next <= 0) return [];
        if (next > line.product.stockQuantity) {
          setError(`"${line.product.name}" chỉ còn ${line.product.stockQuantity} ${line.product.unit}`);
          return [line];
        }
        return [{ ...line, quantity: next }];
      })
    );
  }

  function clearCart() {
    setCart([]);
    setCustomerName("");
    setCustomerPhone("");
    setPaymentMethod("COD");
    setError(null);
  }

  async function checkout() {
    if (!token || cart.length === 0) return;

    setIsSaving(true);
    setError(null);
    setLastOrder(null);

    try {
      const { order, paymentUrl } = await createPosSale(
        {
          items: cart.map((line) => ({ productId: line.product.id, quantity: line.quantity })),
          paymentMethod,
          customerName: customerName.trim() || undefined,
          customerPhone: customerPhone.trim() || undefined,
        },
        token
      );

      clearCart();

      if (paymentMethod === "VNPAY") {
        if (!paymentUrl) {
          throw new Error("Không nhận được đường dẫn thanh toán VNPay");
        }
        window.location.assign(paymentUrl);
        return;
      }

      setLastOrder(order);
      // Tồn kho vừa thay đổi — nạp lại danh sách để lượt bán kế tiếp thấy số đúng.
      await loadProducts(keyword);
      searchRef.current?.focus();
    } catch (err) {
      setError(err instanceof Error ? err.message : "Không lưu được hoá đơn");
    } finally {
      setIsSaving(false);
    }
  }

  return (
    <div className="grid gap-6 lg:grid-cols-[1fr_400px]">
      {/* ------------------------------ Chọn hàng ------------------------------ */}
      <section>
        <div className="relative mb-4">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-navy-400" />
          <input
            ref={searchRef}
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Tìm theo tên hoặc mã sản phẩm..."
            autoFocus
            className="w-full rounded-lg border border-navy-200 bg-white py-2.5 pl-10 pr-10 text-sm outline-none focus:border-navy-900"
          />
          {isSearching && (
            <Loader2 className="absolute right-3 top-1/2 h-4 w-4 -translate-y-1/2 animate-spin text-navy-400" />
          )}
        </div>

        {products.length === 0 && !isSearching ? (
          <p className="rounded-xl border border-dashed border-navy-200 py-16 text-center text-sm text-navy-500">
            Không tìm thấy sản phẩm nào.
          </p>
        ) : (
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 xl:grid-cols-4">
            {products.map((product) => {
              const soldOut = product.stockQuantity <= 0;
              return (
                <button
                  key={product.id}
                  onClick={() => addToCart(product)}
                  disabled={soldOut}
                  className="rounded-xl border border-navy-100 bg-white p-3 text-left transition-colors hover:border-navy-900 disabled:cursor-not-allowed disabled:opacity-50 disabled:hover:border-navy-100"
                >
                  <p className="line-clamp-2 min-h-[2.5rem] text-sm font-medium text-navy-900">
                    {product.name}
                  </p>
                  <p className="mt-1.5 font-bold text-navy-900">{formatCurrency(product.price)}</p>
                  <p className={`mt-0.5 text-xs ${soldOut ? "text-red-600" : "text-navy-500"}`}>
                    {soldOut ? "Hết hàng" : `Còn ${product.stockQuantity} ${product.unit}`}
                  </p>
                </button>
              );
            })}
          </div>
        )}
      </section>

      {/* ------------------------------ Hoá đơn ------------------------------ */}
      <aside className="lg:sticky lg:top-6 lg:self-start">
        <div className="rounded-xl border border-navy-100 bg-white">
          <div className="flex items-center justify-between border-b border-navy-100 px-4 py-3">
            <h2 className="flex items-center gap-2 font-semibold text-navy-900">
              <ShoppingCart className="h-4 w-4" />
              Hoá đơn {itemCount > 0 && `(${itemCount})`}
            </h2>
            {cart.length > 0 && (
              <button onClick={clearCart} className="text-xs text-red-600 hover:underline">
                Xoá hết
              </button>
            )}
          </div>

          {cart.length === 0 ? (
            <p className="px-4 py-10 text-center text-sm text-navy-400">
              Bấm vào sản phẩm bên trái để thêm vào hoá đơn.
            </p>
          ) : (
            <ul className="max-h-[45vh] divide-y divide-navy-100 overflow-y-auto">
              {cart.map((line) => (
                <li key={line.product.id} className="px-4 py-3">
                  <div className="flex items-start justify-between gap-2">
                    <p className="flex-1 text-sm font-medium text-navy-900">{line.product.name}</p>
                    <button
                      onClick={() => changeQuantity(line.product.id, -line.quantity)}
                      aria-label={`Bỏ ${line.product.name}`}
                      className="rounded p-1 text-navy-400 hover:bg-red-50 hover:text-red-600"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <div className="mt-2 flex items-center justify-between">
                    <div className="flex items-center gap-1">
                      <button
                        onClick={() => changeQuantity(line.product.id, -1)}
                        aria-label="Giảm số lượng"
                        className="rounded-md border border-navy-200 p-1 hover:bg-navy-50"
                      >
                        <Minus className="h-3.5 w-3.5" />
                      </button>
                      <span className="w-9 text-center text-sm font-semibold">{line.quantity}</span>
                      <button
                        onClick={() => changeQuantity(line.product.id, 1)}
                        aria-label="Tăng số lượng"
                        className="rounded-md border border-navy-200 p-1 hover:bg-navy-50"
                      >
                        <Plus className="h-3.5 w-3.5" />
                      </button>
                    </div>
                    <span className="text-sm font-semibold text-navy-900">
                      {formatCurrency(line.product.price * line.quantity)}
                    </span>
                  </div>
                </li>
              ))}
            </ul>
          )}

          <div className="space-y-3 border-t border-navy-100 px-4 py-4">
            <div className="grid grid-cols-2 gap-2">
              <input
                value={customerName}
                onChange={(e) => setCustomerName(e.target.value)}
                placeholder="Tên khách (không bắt buộc)"
                className="rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900"
              />
              <input
                value={customerPhone}
                onChange={(e) => setCustomerPhone(e.target.value)}
                placeholder="Số điện thoại"
                inputMode="tel"
                className="rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900"
              />
            </div>

            <fieldset>
              <legend className="mb-2 text-sm font-medium text-navy-700">Phương thức thanh toán</legend>
              <div className="grid grid-cols-2 gap-2">
                <label
                  className={`flex cursor-pointer items-center gap-2 rounded-lg border px-3 py-2.5 text-sm ${
                    paymentMethod === "COD"
                      ? "border-navy-900 bg-navy-50 text-navy-900"
                      : "border-navy-200 text-navy-600"
                  }`}
                >
                  <input
                    type="radio"
                    name="paymentMethod"
                    value="COD"
                    checked={paymentMethod === "COD"}
                    onChange={() => setPaymentMethod("COD")}
                  />
                  <Banknote className="h-4 w-4" />
                  Tiền mặt
                </label>
                <label
                  className={`flex cursor-pointer items-center gap-2 rounded-lg border px-3 py-2.5 text-sm ${
                    paymentMethod === "VNPAY"
                      ? "border-navy-900 bg-navy-50 text-navy-900"
                      : "border-navy-200 text-navy-600"
                  }`}
                >
                  <input
                    type="radio"
                    name="paymentMethod"
                    value="VNPAY"
                    checked={paymentMethod === "VNPAY"}
                    onChange={() => setPaymentMethod("VNPAY")}
                  />
                  <Landmark className="h-4 w-4" />
                  VNPay
                </label>
              </div>
            </fieldset>

            <div className="flex items-center justify-between border-t border-navy-100 pt-3">
              <span className="font-medium text-navy-600">Tổng cộng</span>
              <span className="text-xl font-bold text-navy-900">{formatCurrency(total)}</span>
            </div>

            {error && (
              <div className="flex items-start gap-2 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
                <p>{error}</p>
              </div>
            )}

            {lastOrder && (
              <div className="flex items-start gap-2 rounded-lg bg-green-50 px-3 py-2 text-sm text-green-800">
                <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0" />
                <p>
                  Đã lưu hoá đơn <span className="font-mono font-semibold">{lastOrder.orderCode}</span> —{" "}
                  {formatCurrency(lastOrder.total)}
                </p>
              </div>
            )}

            <Button
              variant="gold"
              size="lg"
              className="w-full"
              disabled={cart.length === 0}
              isLoading={isSaving}
              onClick={checkout}
            >
              {paymentMethod === "VNPAY" ? "Mở VNPay" : "Thanh toán"} {cart.length > 0 && formatCurrency(total)}
            </Button>
            <p className="text-center text-xs text-navy-400">
              {paymentMethod === "VNPAY"
                ? "Hoá đơn chỉ hoàn tất sau khi VNPay xác nhận giao dịch thành công."
                : "Khách trả tiền mặt tại quầy. Hoá đơn được ghi nhận là đã thanh toán."}
            </p>
          </div>
        </div>
      </aside>
    </div>
  );
}
