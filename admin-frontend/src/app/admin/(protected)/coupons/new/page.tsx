import type { Metadata } from "next";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import CouponForm from "@/components/admin/CouponForm";
import { getCategories } from "@/lib/categories";

export const metadata: Metadata = { title: "Thêm mã khuyến mãi" };

export default async function NewCouponPage() {
  const categories = await getCategories().catch(() => []);
  return (
    <div>
      <Link
        href="/admin/coupons"
        className="mb-4 inline-flex items-center gap-1 text-sm text-navy-500 hover:text-navy-900"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Thêm mã khuyến mãi</h1>
      <CouponForm categories={categories} />
    </div>
  );
}
