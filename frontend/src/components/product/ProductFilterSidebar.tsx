import Link from "next/link";
import type { Category } from "@/types";
import { buildUrl, type SearchParams } from "@/lib/queryString";
import { cn } from "@/lib/utils";

interface Props {
  categories: Category[];
  searchParams: SearchParams;
  activeCategory?: string;
  minPrice?: number;
  maxPrice?: number;
}

const PRICE_PRESETS = [
  { label: "Dưới 20.000đ", min: undefined, max: 20000 },
  { label: "20.000đ - 50.000đ", min: 20000, max: 50000 },
  { label: "50.000đ - 100.000đ", min: 50000, max: 100000 },
  { label: "Trên 100.000đ", min: 100000, max: undefined },
];

export default function ProductFilterSidebar({ categories, searchParams, activeCategory, minPrice, maxPrice }: Props) {
  const hasActiveFilter = Boolean(activeCategory || minPrice || maxPrice || getString(searchParams, "q"));

  return (
    <aside className="space-y-6">
      <div className="flex items-center justify-between">
        <h2 className="text-sm font-semibold text-navy-900">Bộ lọc</h2>
        {hasActiveFilter && (
          <Link href="/products" className="text-xs font-medium text-gold-600 hover:underline">
            Xóa bộ lọc
          </Link>
        )}
      </div>

      <div>
        <h3 className="mb-2 text-sm font-semibold text-navy-800">Danh mục</h3>
        <ul className="space-y-1">
          <li>
            <Link
              href={buildUrl("/products", searchParams, { category: undefined, page: undefined })}
              className={cn(
                "block rounded-md px-2 py-1.5 text-sm",
                !activeCategory ? "bg-navy-900 text-white" : "text-navy-700 hover:bg-navy-50"
              )}
            >
              Tất cả sản phẩm
            </Link>
          </li>
          {categories.map((category) => (
            <li key={category.id}>
              <Link
                href={buildUrl("/products", searchParams, { category: category.slug, page: undefined })}
                className={cn(
                  "block rounded-md px-2 py-1.5 text-sm",
                  activeCategory === category.slug ? "bg-navy-900 text-white" : "text-navy-700 hover:bg-navy-50"
                )}
              >
                {category.name}
              </Link>
            </li>
          ))}
        </ul>
      </div>

      <div>
        <h3 className="mb-2 text-sm font-semibold text-navy-800">Khoảng giá</h3>
        <ul className="mb-3 space-y-1">
          {PRICE_PRESETS.map((preset) => {
            const isActive = minPrice === preset.min && maxPrice === preset.max;
            return (
              <li key={preset.label}>
                <Link
                  href={buildUrl("/products", searchParams, {
                    minPrice: preset.min,
                    maxPrice: preset.max,
                    page: undefined,
                  })}
                  className={cn(
                    "block rounded-md px-2 py-1.5 text-sm",
                    isActive ? "bg-navy-900 text-white" : "text-navy-700 hover:bg-navy-50"
                  )}
                >
                  {preset.label}
                </Link>
              </li>
            );
          })}
        </ul>

        <form action="/products" method="get" className="flex items-center gap-2">
          {activeCategory && <input type="hidden" name="category" value={activeCategory} />}
          {getString(searchParams, "q") && <input type="hidden" name="q" value={getString(searchParams, "q")} />}
          {getString(searchParams, "sort") && <input type="hidden" name="sort" value={getString(searchParams, "sort")} />}
          <input
            type="number"
            name="minPrice"
            min={0}
            defaultValue={minPrice}
            placeholder="Từ"
            className="w-full rounded-md border border-navy-100 px-2 py-1.5 text-sm focus:border-navy-300 focus:outline-none"
          />
          <span className="text-navy-400">-</span>
          <input
            type="number"
            name="maxPrice"
            min={0}
            defaultValue={maxPrice}
            placeholder="Đến"
            className="w-full rounded-md border border-navy-100 px-2 py-1.5 text-sm focus:border-navy-300 focus:outline-none"
          />
          <button
            type="submit"
            className="shrink-0 rounded-md bg-navy-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-navy-800"
          >
            Áp dụng
          </button>
        </form>
      </div>
    </aside>
  );
}

function getString(sp: SearchParams, key: string): string | undefined {
  const value = sp[key];
  return typeof value === "string" ? value : undefined;
}
