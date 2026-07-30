import Image from "next/image";
import Link from "next/link";
import type { Metadata } from "next";
import { Pencil, Plus } from "lucide-react";
import { auth } from "@/auth";
import { getAdminProducts } from "@/lib/admin";
import { formatCurrency } from "@/lib/utils";
import Button from "@/components/ui/Button";
import DeleteButton from "@/components/admin/DeleteButton";
import type { SearchParams } from "@/lib/queryString";

export const metadata: Metadata = { title: "Quản lý sản phẩm" };

interface AdminProductsPageProps {
  searchParams: Promise<SearchParams>;
}

export default async function AdminProductsPage({ searchParams }: AdminProductsPageProps) {
  const sp = await searchParams;
  const q = typeof sp.q === "string" ? sp.q : undefined;

  const session = await auth();
  if (!session?.accessToken) return null;

  const result = await getAdminProducts(session.accessToken, q, 0, 100);

  return (
    <div>
      <div className="mb-6 flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl font-bold text-navy-900">Quản lý sản phẩm ({result.totalItems})</h1>
        <div className="flex items-center gap-3">
          <form className="flex items-center">
            <input
              type="search"
              name="q"
              defaultValue={q}
              placeholder="Tìm sản phẩm..."
              className="rounded-md border border-navy-200 px-3 py-2 text-sm focus:border-navy-400 focus:outline-none"
            />
          </form>
          <Link href="/admin/products/new">
            <Button variant="gold">
              <Plus className="h-4 w-4" /> Thêm sản phẩm
            </Button>
          </Link>
        </div>
      </div>

      <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
        <table className="w-full text-sm">
          <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
            <tr>
              <th className="px-4 py-3">Sản phẩm</th>
              <th className="px-4 py-3">Danh mục</th>
              <th className="px-4 py-3">Giá</th>
              <th className="px-4 py-3">Kho</th>
              <th className="px-4 py-3">Trạng thái</th>
              <th className="px-4 py-3 text-right">Thao tác</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-navy-100">
            {result.items.map((product) => (
              <tr key={product.id}>
                <td className="px-4 py-3">
                  <div className="flex items-center gap-3">
                    <div className="relative h-10 w-10 shrink-0 overflow-hidden rounded-md bg-navy-50">
                      <Image
                        src={product.thumbnailUrl || "https://placehold.co/100x100/eef2f7/14294a.png?text=SP"}
                        alt={product.name}
                        fill
                        sizes="40px"
                        className="object-cover"
                      />
                    </div>
                    <span className="line-clamp-1 font-medium text-navy-900">{product.name}</span>
                  </div>
                </td>
                <td className="px-4 py-3 text-navy-600">{product.categoryName}</td>
                <td className="px-4 py-3 text-navy-900">
                  {formatCurrency(product.salePrice ?? product.price)}
                  {product.salePrice != null && (
                    <span className="ml-1 text-xs text-navy-400 line-through">{formatCurrency(product.price)}</span>
                  )}
                </td>
                <td className="px-4 py-3 text-navy-600">{product.stockQuantity}</td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-1">
                    <span
                      className={`rounded-full px-2 py-0.5 text-xs ${product.isActive ? "bg-green-100 text-green-700" : "bg-navy-100 text-navy-500"}`}
                    >
                      {product.isActive ? "Đang bán" : "Ngừng bán"}
                    </span>
                    {product.isFeatured && (
                      <span className="rounded-full bg-gold-100 px-2 py-0.5 text-xs text-gold-700">Nổi bật</span>
                    )}
                  </div>
                </td>
                <td className="px-4 py-3">
                  <div className="flex items-center justify-end gap-1">
                    <Link
                      href={`/admin/products/${product.id}/edit`}
                      className="rounded-md p-1.5 text-navy-400 hover:bg-navy-50 hover:text-navy-900"
                      aria-label="Sửa"
                    >
                      <Pencil className="h-4 w-4" />
                    </Link>
                    <DeleteButton
                      resource="products"
                      id={product.id}
                      confirmMessage={`Xóa sản phẩm "${product.name}"?`}
                    />
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>

        {result.items.length === 0 && (
          <div className="px-4 py-16 text-center text-navy-400">Chưa có sản phẩm nào.</div>
        )}
      </div>
    </div>
  );
}
