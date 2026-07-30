"use client";

import Image from "next/image";
import Link from "next/link";
import { Minus, Plus, Trash2 } from "lucide-react";
import { useCartStore, type CartItem } from "@/store/cartStore";
import { formatCurrency } from "@/lib/utils";

export default function CartItemRow({ item }: { item: CartItem }) {
  const updateQuantity = useCartStore((state) => state.updateQuantity);
  const removeItem = useCartStore((state) => state.removeItem);
  const unitPrice = item.salePrice ?? item.price;

  return (
    <div className="flex items-center gap-4 border-b border-navy-100 py-4 last:border-b-0">
      <Link href={`/products/${item.slug}`} className="relative h-20 w-20 shrink-0 overflow-hidden rounded-lg bg-navy-50">
        <Image
          src={item.thumbnailUrl || "https://placehold.co/200x200/eef2f7/14294a.png?text=SP"}
          alt={item.name}
          fill
          sizes="80px"
          className="object-cover"
        />
      </Link>

      <div className="min-w-0 flex-1">
        <Link href={`/products/${item.slug}`} className="line-clamp-2 text-sm font-medium text-navy-900 hover:underline">
          {item.name}
        </Link>
        <p className="mt-1 text-sm text-gold-600">
          {formatCurrency(unitPrice)} <span className="text-xs text-navy-400">/ {item.unit}</span>
        </p>
      </div>

      <div className="flex items-center rounded-lg border border-navy-200">
        <button
          type="button"
          aria-label="Giảm số lượng"
          onClick={() => updateQuantity(item.productId, item.quantity - 1)}
          className="p-2 text-navy-700 hover:bg-navy-50"
        >
          <Minus className="h-3.5 w-3.5" />
        </button>
        <span className="w-8 text-center text-sm font-medium text-navy-900">{item.quantity}</span>
        <button
          type="button"
          aria-label="Tăng số lượng"
          onClick={() => updateQuantity(item.productId, Math.min(item.stockQuantity, item.quantity + 1))}
          disabled={item.quantity >= item.stockQuantity}
          className="p-2 text-navy-700 hover:bg-navy-50 disabled:opacity-40"
        >
          <Plus className="h-3.5 w-3.5" />
        </button>
      </div>

      <p className="hidden w-28 shrink-0 text-right text-sm font-semibold text-navy-900 sm:block">
        {formatCurrency(unitPrice * item.quantity)}
      </p>

      <button
        type="button"
        aria-label="Xóa sản phẩm"
        onClick={() => removeItem(item.productId)}
        className="shrink-0 p-2 text-navy-400 hover:text-red-600"
      >
        <Trash2 className="h-5 w-5" />
      </button>
    </div>
  );
}
