import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { auth } from "@/auth";
import { ApiError } from "@/lib/api";
import { getAdminCouponById } from "@/lib/coupons";
import { getCategories } from "@/lib/categories";
import { getAdminProductById } from "@/lib/admin";
import CouponForm, { type SelectedProduct } from "@/components/admin/CouponForm";

export const metadata: Metadata = { title: "Sửa mã khuyến mãi" };

export default async function EditCouponPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const session = await auth();
  if (!session?.accessToken) return null;

  // Tải song song: danh mục và mã khuyến mãi không phụ thuộc nhau,
  // chờ lần lượt sẽ cộng dồn độ trễ không cần thiết.
  let coupon;
  const [categories, couponResult] = await Promise.all([
    getCategories().catch(() => []),
    getAdminCouponById(id, session.accessToken).catch((error) => error as Error),
  ]);
  if (couponResult instanceof Error) {
    if (couponResult instanceof ApiError && couponResult.status === 404) {
      notFound();
    }
    throw couponResult;
  }
  coupon = couponResult;

  // Lấy TÊN các sản phẩm đã gắn với mã để ô tìm kiếm hiển thị chip sẵn.
  // Sản phẩm đã bị xóa thì bỏ qua (coi như không còn trong phạm vi áp dụng).
  const initialProducts: SelectedProduct[] = (
    await Promise.all(
      coupon.productIds.map((pid) =>
        getAdminProductById(pid, session.accessToken!)
          .then((p) => ({ id: p.id, name: p.name }))
          .catch(() => null)
      )
    )
  ).filter((p): p is SelectedProduct => p !== null);

  return (
    <div>
      <Link
        href="/admin/coupons"
        className="mb-4 inline-flex items-center gap-1 text-sm text-navy-500 hover:text-navy-900"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>
      <h1 className="mb-6 text-xl font-bold text-navy-900">
        Sửa mã <span className="font-mono">{coupon.code}</span>
      </h1>
      <CouponForm coupon={coupon} categories={categories} initialProducts={initialProducts} />
    </div>
  );
}
