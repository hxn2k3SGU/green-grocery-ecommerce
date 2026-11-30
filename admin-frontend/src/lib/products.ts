import { apiFetch, buildQueryString } from "@/lib/api";
import type { PageResponse, ProductDetail, ProductSummary, ProductReview } from "@/types";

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
  return apiFetch<PageResponse<ProductSummary>>(`/products${qs}`, { next: { revalidate: 30 } });
}

export function getFeaturedProducts(): Promise<ProductSummary[]> {
  return apiFetch<ProductSummary[]>("/products/featured", { next: { revalidate: 60 } });
}

export function getProductBySlug(slug: string): Promise<ProductDetail> {
  return apiFetch<ProductDetail>(`/products/${slug}`, { next: { revalidate: 30 } });
}

export function getProductReviews(productId: number): Promise<PageResponse<ProductReview>> {
  return apiFetch<PageResponse<ProductReview>>(`/products/${productId}/reviews?page=0&size=20`, {
    next: { revalidate: 15 },
  });
}

export function saveProductReview(productId: number, token: string,
  payload: { rating: number; title?: string; comment?: string }): Promise<ProductReview> {
  return apiFetch<ProductReview>(`/products/${productId}/reviews/me`, {
    method: "PUT", token, body: JSON.stringify(payload),
  });
}
