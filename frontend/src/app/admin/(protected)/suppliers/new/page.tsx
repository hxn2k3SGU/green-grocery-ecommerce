import type { Metadata } from "next";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import SupplierForm from "@/components/admin/SupplierForm";

export const metadata: Metadata = { title: "Thêm nhà cung cấp" };

export default function NewSupplierPage() {
  return (
    <div>
      <Link
        href="/admin/suppliers"
        className="mb-4 inline-flex items-center gap-1 text-sm text-navy-500 hover:text-navy-900"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Thêm nhà cung cấp</h1>
      <SupplierForm />
    </div>
  );
}
