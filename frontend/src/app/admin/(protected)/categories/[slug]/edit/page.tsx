import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { getCategoryBySlug } from "@/lib/categories";
import { ApiError } from "@/lib/api";
import CategoryForm from "@/components/admin/CategoryForm";

export const metadata: Metadata = { title: "Sửa danh mục" };

interface EditCategoryPageProps {
  params: Promise<{ slug: string }>;
}

export default async function EditCategoryPage({ params }: EditCategoryPageProps) {
  const { slug } = await params;

  const category = await getCategoryBySlug(slug).catch((error) => {
    if (error instanceof ApiError && error.status === 404) notFound();
    throw error;
  });

  return (
    <div>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Sửa danh mục</h1>
      <CategoryForm category={category} />
    </div>
  );
}
