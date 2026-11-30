import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { auth } from "@/auth";
import { ApiError } from "@/lib/api";
import { getAdminCouponById } from "@/lib/coupons";
import { getCategories } from "@/lib/categories";
import CouponForm from "@/components/admin/CouponForm";

export const metadata: Metadata = { title: "Sửa mã khuyến mãi" };

export default async function EditCouponPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const session = await auth();
  if (!session?.accessToken) return null;

  const categories = await getCategories().catch(() => []);
  let coupon;
  try {
    coupon = await getAdminCouponById(id, session.accessToken);
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      notFound();
    }
    throw error;
  }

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
      <CouponForm coupon={coupon} categories={categories} />
    </div>
  );
}
