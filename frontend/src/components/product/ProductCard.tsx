import Image from "next/image";
import Link from "next/link";
import type { ProductSummary } from "@/types";
import { formatCurrency } from "@/lib/utils";

export default function ProductCard({ product }: { product: ProductSummary }) {
  const hasDiscount = product.salePrice != null && product.salePrice < product.price;
  const discountPercent = hasDiscount
    ? Math.round((1 - product.salePrice! / product.price) * 100)
    : 0;
  const outOfStock = product.stockQuantity <= 0;

  return (
    <Link
      href={`/products/${product.slug}`}
      className="group flex flex-col overflow-hidden rounded-xl border border-navy-100 bg-white transition-shadow hover:shadow-lg"
    >
      <div className="relative aspect-square w-full overflow-hidden bg-navy-50">
        <Image
          src={product.thumbnailUrl || "https://placehold.co/600x600/eef2f7/14294a.png?text=San+pham"}
          alt={product.name}
          fill
          sizes="(max-width: 640px) 50vw, (max-width: 1024px) 33vw, 20vw"
          className="object-cover transition-transform duration-300 group-hover:scale-105"
        />
        {hasDiscount && (
          <span className="absolute left-2 top-2 rounded-full bg-red-600 px-2 py-1 text-xs font-semibold text-white">
            -{discountPercent}%
          </span>
        )}
        {outOfStock && (
          <div className="absolute inset-0 flex items-center justify-center bg-white/70">
            <span className="rounded-full bg-navy-900 px-3 py-1 text-xs font-semibold text-white">
              Hết hàng
            </span>
          </div>
        )}
      </div>

      <div className="flex flex-1 flex-col gap-1 p-3">
        <span className="text-xs text-navy-500">{product.categoryName}</span>
        <h3 className="line-clamp-2 min-h-[2.5rem] text-sm font-medium text-navy-900">
          {product.name}
        </h3>
        <div className="mt-auto flex items-baseline gap-2 pt-1">
          <span className="text-base font-semibold text-gold-600">
            {formatCurrency(hasDiscount ? product.salePrice! : product.price)}
          </span>
          {hasDiscount && (
            <span className="text-xs text-navy-400 line-through">
              {formatCurrency(product.price)}
            </span>
          )}
          <span className="text-xs text-navy-400">/ {product.unit}</span>
        </div>
      </div>
    </Link>
  );
}
