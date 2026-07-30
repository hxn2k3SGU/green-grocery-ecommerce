import { apiFetch } from "@/lib/api";
import type { Category } from "@/types";

export function getCategories(): Promise<Category[]> {
  return apiFetch<Category[]>("/categories", { cache: "no-store" });
}

export function getCategoryBySlug(slug: string): Promise<Category> {
  return apiFetch<Category>(`/categories/${slug}`, { cache: "no-store" });
}
