import type { Metadata } from "next";
import ProductCard from "@/components/product/ProductCard";
import ProductFilterSidebar from "@/components/product/ProductFilterSidebar";
import SortSelect from "@/components/product/SortSelect";
import Pagination from "@/components/product/Pagination";
import { getCategories } from "@/lib/categories";
import { searchProducts } from "@/lib/products";
import { getNumberParam, getStringParam, type SearchParams } from "@/lib/queryString";

interface ProductsPageProps {
  searchParams: Promise<SearchParams>;
}

export async function generateMetadata({ searchParams }: ProductsPageProps): Promise<Metadata> {
  const sp = await searchParams;
  const category = getStringParam(sp, "category");
  const q = getStringParam(sp, "q");

  if (q) {
    return { title: `Kết quả tìm kiếm cho "${q}"` };
  }
  if (category) {
    const categories = await getCategories().catch(() => []);
    const found = categories.find((c) => c.slug === category);
    if (found) return { title: found.name };
  }
  return { title: "Tất cả sản phẩm" };
}

export default async function ProductsPage({ searchParams }: ProductsPageProps) {
  const sp = await searchParams;

  const category = getStringParam(sp, "category");
  const minPrice = getNumberParam(sp, "minPrice");
  const maxPrice = getNumberParam(sp, "maxPrice");
  const q = getStringParam(sp, "q");
  const sort = getStringParam(sp, "sort");
  const page = getNumberParam(sp, "page") ?? 0;
  const featured = getStringParam(sp, "featured") === "true" ? true : undefined;

  const [categories, result] = await Promise.all([
    getCategories().catch(() => []),
    searchProducts({ category, minPrice, maxPrice, q, sort, featured, page, size: 12 }),
  ]);

  return (
    <div className="mx-auto max-w-7xl px-4 py-6 sm:px-6 lg:px-8">
      {q && (
        <p className="mb-4 text-sm text-navy-600">
          Kết quả tìm kiếm cho <span className="font-semibold text-navy-900">&ldquo;{q}&rdquo;</span>
        </p>
      )}

      <div className="grid gap-8 lg:grid-cols-[240px_1fr]">
        <ProductFilterSidebar
          categories={categories}
          searchParams={sp}
          activeCategory={category}
          minPrice={minPrice}
          maxPrice={maxPrice}
        />

        <div>
          <div className="mb-4 flex items-center justify-between">
            <p className="text-sm text-navy-600">{result.totalItems} sản phẩm</p>
            <SortSelect currentSort={sort} />
          </div>

          {result.items.length === 0 ? (
            <div className="rounded-xl border border-dashed border-navy-200 py-16 text-center text-navy-500">
              Không tìm thấy sản phẩm phù hợp.
            </div>
          ) : (
            <div className="grid grid-cols-2 gap-4 sm:grid-cols-3 xl:grid-cols-4">
              {result.items.map((product) => (
                <ProductCard key={product.id} product={product} />
              ))}
            </div>
          )}

          <Pagination page={result.page} totalPages={result.totalPages} searchParams={sp} />
        </div>
      </div>
    </div>
  );
}
