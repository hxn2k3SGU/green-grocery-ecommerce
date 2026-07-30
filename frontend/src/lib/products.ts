import { apiFetch, buildQueryString } from "@/lib/api";
import type { PageResponse, ProductDetail, ProductSummary } from "@/types";

export interface ProductSearchParams {
  category?: string;
  minPrice?: number;
  maxPrice?: number;
  q?: string;
  featured?: boolean;
  sort?: string;
  page?: number;
  size?: number;
}

export function searchProducts(params: ProductSearchParams = {}): Promise<PageResponse<ProductSummary>> {
  const qs = buildQueryString({
    category: params.category,
    minPrice: params.minPrice,
    maxPrice: params.maxPrice,
    q: params.q,
    featured: params.featured,
    sort: params.sort,
    page: params.page ?? 0,
    size: params.size ?? 12,
  });
  return apiFetch<PageResponse<ProductSummary>>(`/products${qs}`, { cache: "no-store" });
}

export function getFeaturedProducts(): Promise<ProductSummary[]> {
  return apiFetch<ProductSummary[]>("/products/featured", { cache: "no-store" });
}

export function getProductBySlug(slug: string): Promise<ProductDetail> {
  return apiFetch<ProductDetail>(`/products/${slug}`, { cache: "no-store" });
}
