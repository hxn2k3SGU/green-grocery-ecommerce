import type { Metadata } from "next";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import EmployeeForm from "@/components/admin/EmployeeForm";

export const metadata: Metadata = { title: "Thêm nhân viên" };

export default function NewEmployeePage() {
  return (
    <div>
      <Link
        href="/admin/employees"
        className="mb-4 inline-flex items-center gap-1 text-sm text-navy-500 hover:text-navy-900"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Thêm nhân viên</h1>
      <EmployeeForm />
    </div>
  );
}
