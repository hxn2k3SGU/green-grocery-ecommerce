import Image from "next/image";
import Link from "next/link";
import type { ProductSummary } from "@/types";
import { formatCurrency } from "@/lib/utils";

export default function ChatProductResult({ product }: { product: ProductSummary }) {
  const hasDiscount = product.salePrice != null && product.salePrice < product.price;

  return (
    <Link
      href={`/products/${product.slug}`}
      className="flex w-32 shrink-0 flex-col overflow-hidden rounded-lg border border-navy-100 bg-white transition-shadow hover:shadow-md"
    >
      <div className="relative aspect-square w-full bg-navy-50">
        <Image
          src={product.thumbnailUrl || "https://placehold.co/200x200/eef2f7/14294a.png?text=SP"}
          alt={product.name}
          fill
          sizes="128px"
          className="object-cover"
        />
      </div>
      <div className="flex flex-1 flex-col gap-0.5 p-2">
        <p className="line-clamp-2 text-xs font-medium text-navy-900">{product.name}</p>
        <p className="mt-auto text-xs font-semibold text-gold-600">
          {formatCurrency(hasDiscount ? product.salePrice! : product.price)}
        </p>
      </div>
    </Link>
  );
}
