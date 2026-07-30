import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { ArrowLeft } from "lucide-react";
import { auth } from "@/auth";
import { ApiError } from "@/lib/api";
import { getEmployeeById } from "@/lib/backoffice";
import EmployeeForm from "@/components/admin/EmployeeForm";

export const metadata: Metadata = { title: "Sửa nhân viên" };

export default async function EditEmployeePage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const session = await auth();
  if (!session?.accessToken) return null;

  let employee;
  try {
    employee = await getEmployeeById(id, session.accessToken);
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      notFound();
    }
    throw error;
  }

  return (
    <div>
      <Link
        href="/admin/employees"
        className="mb-4 inline-flex items-center gap-1 text-sm text-navy-500 hover:text-navy-900"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>
      <h1 className="mb-1 text-xl font-bold text-navy-900">{employee.fullName}</h1>
      <p className="mb-6 font-mono text-xs text-navy-400">{employee.employeeCode}</p>
      <EmployeeForm employee={employee} />
    </div>
  );
}
