import type { Metadata } from "next";
import Link from "next/link";
import { Pencil, Plus, Users } from "lucide-react";
import { auth } from "@/auth";
import { getEmployees } from "@/lib/backoffice";
import { formatCurrency, formatDateOnly } from "@/lib/utils";
import Button from "@/components/ui/Button";
import DeleteButton from "@/components/admin/DeleteButton";

export const metadata: Metadata = { title: "Quản lý nhân viên" };

export default async function EmployeesPage({
  searchParams,
}: {
  searchParams: Promise<{ status?: string }>;
}) {
  const { status } = await searchParams;
  const session = await auth();
  if (!session?.accessToken) return null;

  const result = await getEmployees(session.accessToken, status, 0, 100);

  return (
    <div>
      <div className="mb-6 flex items-center justify-between gap-4">
        <div>
          <h1 className="text-xl font-bold text-navy-900">Nhân viên ({result.totalItems})</h1>
          <p className="mt-1 text-sm text-navy-500">
            Mỗi nhân viên có một tài khoản đăng nhập riêng vào khu quản trị.
          </p>
        </div>
        <Link href="/admin/employees/new">
          <Button variant="gold">
            <Plus className="h-4 w-4" /> Thêm nhân viên
          </Button>
        </Link>
      </div>

      <div className="mb-4 flex gap-2">
        <FilterTab href="/admin/employees" label="Tất cả" active={!status} />
        <FilterTab href="/admin/employees?status=ACTIVE" label="Đang làm việc" active={status === "ACTIVE"} />
        <FilterTab href="/admin/employees?status=INACTIVE" label="Đã nghỉ" active={status === "INACTIVE"} />
      </div>

      {result.items.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-xl border border-dashed border-navy-200 py-20 text-center">
          <Users className="h-12 w-12 text-navy-200" />
          <p className="text-navy-500">Chưa có nhân viên nào.</p>
          <Link href="/admin/employees/new" className="text-sm font-medium text-navy-900 hover:underline">
            Thêm nhân viên đầu tiên
          </Link>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
          <table className="w-full text-sm">
            <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
              <tr>
                <th className="px-4 py-3">Mã</th>
                <th className="px-4 py-3">Nhân viên</th>
                <th className="px-4 py-3">Chức vụ</th>
                <th className="px-4 py-3">Vai trò</th>
                <th className="px-4 py-3 text-right">Lương cơ bản</th>
                <th className="px-4 py-3">Vào làm</th>
                <th className="px-4 py-3">Trạng thái</th>
                <th className="px-4 py-3 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-navy-100">
              {result.items.map((e) => (
                <tr key={e.id}>
                  <td className="px-4 py-3 font-mono text-xs text-navy-500">{e.employeeCode}</td>
                  <td className="px-4 py-3">
                    <p className="font-medium text-navy-900">{e.fullName}</p>
                    <p className="mt-0.5 text-xs text-navy-400">{e.email}</p>
                  </td>
                  <td className="px-4 py-3 text-navy-600">{e.position}</td>
                  <td className="px-4 py-3">
                    <span
                      className={`rounded-full px-2 py-1 text-xs font-medium ${
                        e.role === "MANAGER" ? "bg-gold-100 text-gold-800" : "bg-navy-100 text-navy-700"
                      }`}
                    >
                      {e.role === "MANAGER" ? "Quản lý" : "Nhân viên"}
                    </span>
                  </td>
                  <td className="px-4 py-3 text-right font-medium text-navy-800">
                    {formatCurrency(e.baseSalary)}
                  </td>
                  <td className="px-4 py-3 text-navy-600">{formatDateOnly(e.hiredAt)}</td>
                  <td className="px-4 py-3">
                    {e.status === "ACTIVE" ? (
                      <span className="rounded-full bg-green-100 px-2 py-1 text-xs font-medium text-green-700">
                        Đang làm
                      </span>
                    ) : (
                      <span className="rounded-full bg-navy-100 px-2 py-1 text-xs font-medium text-navy-600">
                        Đã nghỉ
                      </span>
                    )}
                  </td>
                  <td className="px-4 py-3">
                    <div className="flex items-center justify-end gap-1">
                      <Link
                        href={`/admin/employees/${e.id}/edit`}
                        className="rounded-md p-1.5 text-navy-400 hover:bg-navy-50 hover:text-navy-900"
                        aria-label="Sửa"
                      >
                        <Pencil className="h-4 w-4" />
                      </Link>
                      <DeleteButton
                        resource="employees"
                        id={e.id}
                        confirmMessage={`Xoá nhân viên "${e.fullName}"? Tài khoản đăng nhập cũng bị xoá theo.`}
                      />
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}

function FilterTab({ href, label, active }: { href: string; label: string; active: boolean }) {
  return (
    <Link
      href={href}
      className={`rounded-lg px-3 py-1.5 text-sm font-medium ${
        active ? "bg-navy-900 text-white" : "bg-white text-navy-600 hover:bg-navy-50"
      }`}
    >
      {label}
    </Link>
  );
}
