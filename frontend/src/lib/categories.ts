import { apiFetch } from "@/lib/api";
import type { Category } from "@/types";

export function getCategories(): Promise<Category[]> {
  return apiFetch<Category[]>("/categories", { next: { revalidate: 300 } });
}

export function getCategoryBySlug(slug: string): Promise<Category> {
  return apiFetch<Category>(`/categories/${slug}`, { next: { revalidate: 300 } });
}
