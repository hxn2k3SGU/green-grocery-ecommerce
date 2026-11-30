import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { auth } from "@/auth";
import { ApiError } from "@/lib/api";
import { getSupplierById } from "@/lib/backoffice";
import SupplierForm from "@/components/admin/SupplierForm";

export const metadata: Metadata = { title: "Sửa nhà cung cấp" };

export default async function EditSupplierPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const session = await auth();
  if (!session?.accessToken) return null;

  let supplier;
  try {
    supplier = await getSupplierById(id, session.accessToken);
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      notFound();
    }
    throw error;
  }

  return (
    <div>
      <Link
        href="/admin/suppliers"
        className="mb-4 inline-flex items-center gap-1 text-sm text-navy-500 hover:text-navy-900"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Sửa {supplier.name}</h1>
      <SupplierForm supplier={supplier} />
    </div>
  );
}
