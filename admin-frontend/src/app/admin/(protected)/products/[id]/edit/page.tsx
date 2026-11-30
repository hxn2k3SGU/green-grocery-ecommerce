import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { auth } from "@/auth";
import { getCategories } from "@/lib/categories";
import { getAdminProductById } from "@/lib/admin";
import { ApiError } from "@/lib/api";
import ProductForm from "@/components/admin/ProductForm";

export const metadata: Metadata = { title: "Sửa sản phẩm" };

interface EditProductPageProps {
  params: Promise<{ id: string }>;
}

export default async function EditProductPage({ params }: EditProductPageProps) {
  const { id } = await params;
  const session = await auth();
  if (!session?.accessToken) return null;

  const [categories, product] = await Promise.all([
    getCategories(),
    getAdminProductById(id, session.accessToken).catch((error) => {
      if (error instanceof ApiError && error.status === 404) notFound();
      throw error;
    }),
  ]);

  return (
    <div>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Sửa sản phẩm</h1>
      <ProductForm categories={categories} product={product} />
    </div>
  );
}
