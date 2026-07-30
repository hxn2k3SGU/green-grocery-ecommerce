import ProductCard from "@/components/product/ProductCard";
import type { ProductSummary } from "@/types";

export default function FeaturedProducts({ products }: { products: ProductSummary[] }) {
  if (products.length === 0) {
    return null;
  }

  return (
    <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 lg:grid-cols-4">
      {products.map((product) => (
        <ProductCard key={product.id} product={product} />
      ))}
    </div>
  );
}
