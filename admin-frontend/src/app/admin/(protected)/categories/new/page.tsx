import type { Metadata } from "next";
import CategoryForm from "@/components/admin/CategoryForm";

export const metadata: Metadata = { title: "Thêm danh mục" };

export default function NewCategoryPage() {
  return (
    <div>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Thêm danh mục mới</h1>
      <CategoryForm />
    </div>
  );
}
