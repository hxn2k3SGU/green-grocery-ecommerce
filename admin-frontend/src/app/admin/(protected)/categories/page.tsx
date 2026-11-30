import Image from "next/image";
import Link from "next/link";
import type { Metadata } from "next";
import { Pencil, Plus } from "lucide-react";
import { getCategories } from "@/lib/categories";
import Button from "@/components/ui/Button";
import DeleteButton from "@/components/admin/DeleteButton";

export const metadata: Metadata = { title: "Quản lý danh mục" };

export default async function AdminCategoriesPage() {
  const categories = await getCategories();

  return (
    <div>
      <div className="mb-6 flex items-center justify-between">
        <h1 className="text-xl font-bold text-navy-900">Quản lý danh mục ({categories.length})</h1>
        <Link href="/admin/categories/new">
          <Button variant="gold">
            <Plus className="h-4 w-4" /> Thêm danh mục
          </Button>
        </Link>
      </div>

      <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
        <table className="w-full text-sm">
          <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
            <tr>
              <th className="px-4 py-3">Danh mục</th>
              <th className="px-4 py-3">Slug</th>
              <th className="px-4 py-3">Thứ tự</th>
              <th className="px-4 py-3 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-navy-100">
            {categories.map((category) => (
              <tr key={category.id}>
                <td className="px-4 py-3">
                  <div className="flex items-center gap-3">
                    <div className="relative h-10 w-10 shrink-0 overflow-hidden rounded-md bg-navy-50">
                      <Image
                        src={category.imageUrl || "https://placehold.co/100x100/0b2545/ffffff.png?text=DM"}
                        alt={category.name}
                        fill
                        sizes="40px"
                        className="object-cover"
                      />
                    </div>
                    <span className="font-medium text-navy-900">{category.name}</span>
                  </div>
                </td>
                <td className="px-4 py-3 text-navy-500">{category.slug}</td>
                <td className="px-4 py-3 text-navy-600">{category.sortOrder}</td>
                <td className="px-4 py-3">
                  <div className="flex items-center justify-end gap-1">
                    <Link
                      href={`/admin/categories/${category.slug}/edit`}
                      className="rounded-md p-1.5 text-navy-400 hover:bg-navy-50 hover:text-navy-900"
                      aria-label="Sửa"
                    >
                      <Pencil className="h-4 w-4" />
                    </Link>
                    <DeleteButton
                      resource="categories"
                      id={category.id}
                      confirmMessage={`Xóa danh mục "${category.name}"? Các sản phẩm thuộc danh mục này sẽ bị ảnh hưởng.`}
                    />
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
