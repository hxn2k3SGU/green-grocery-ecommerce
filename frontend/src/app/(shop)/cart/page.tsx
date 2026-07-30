"use client";

import Link from "next/link";
import { ShoppingCart } from "lucide-react";
import { cartTotalPrice, useCartStore } from "@/store/cartStore";
import { useHasMounted } from "@/hooks/useHasMounted";
import { formatCurrency } from "@/lib/utils";
import CartItemRow from "@/components/cart/CartItemRow";
import Button from "@/components/ui/Button";

export default function CartPage() {
  const mounted = useHasMounted();
  const items = useCartStore((state) => state.items);
  const subtotal = cartTotalPrice(items);

  if (!mounted) {
    return <div className="mx-auto max-w-5xl px-4 py-16" />;
  }

  if (items.length === 0) {
    return (
      <div className="mx-auto flex max-w-5xl flex-col items-center gap-4 px-4 py-24 text-center">
        <ShoppingCart className="h-16 w-16 text-navy-200" />
        <h1 className="text-xl font-bold text-navy-900">Giỏ hàng của bạn đang trống</h1>
        <p className="text-sm text-navy-500">Hãy khám phá các sản phẩm tạp hóa của chúng tôi.</p>
        <Link href="/products">
          <Button variant="gold" size="lg">Tiếp tục mua sắm</Button>
        </Link>
      </div>
    );
  }

  return (
    <div className="mx-auto max-w-5xl px-4 py-6 sm:px-6 lg:px-8">
      <h1 className="mb-6 text-xl font-bold text-navy-900">Giỏ hàng ({items.length} sản phẩm)</h1>

      <div className="grid gap-8 lg:grid-cols-[1fr_320px]">
        <div className="rounded-xl border border-navy-100 px-4">
          {items.map((item) => (
            <CartItemRow key={item.productId} item={item} />
          ))}
        </div>

        <div className="h-fit rounded-xl border border-navy-100 p-5">
          <h2 className="mb-4 text-sm font-semibold text-navy-900">Tóm tắt đơn hàng</h2>
          <div className="flex items-center justify-between text-sm text-navy-600">
            <span>Tạm tính</span>
            <span className="font-medium text-navy-900">{formatCurrency(subtotal)}</span>
          </div>
          <p className="mt-1 text-xs text-navy-400">Phí vận chuyển được tính ở bước thanh toán.</p>

          <Link href="/checkout" className="mt-5 block">
            <Button variant="gold" size="lg" className="w-full">
              Tiến hành thanh toán
            </Button>
          </Link>
          <Link href="/products" className="mt-2 block text-center text-sm text-navy-600 hover:text-navy-900">
            Tiếp tục mua sắm
          </Link>
        </div>
      </div>
    </div>
  );
}
