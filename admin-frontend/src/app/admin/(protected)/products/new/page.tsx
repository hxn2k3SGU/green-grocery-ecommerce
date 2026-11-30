import type { Metadata } from "next";
import { getCategories } from "@/lib/categories";
import ProductForm from "@/components/admin/ProductForm";

export const metadata: Metadata = { title: "Thêm sản phẩm" };

export default async function NewProductPage() {
  const categories = await getCategories();

  return (
    <div>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Thêm sản phẩm mới</h1>
      <ProductForm categories={categories} />
    </div>
  );
}
