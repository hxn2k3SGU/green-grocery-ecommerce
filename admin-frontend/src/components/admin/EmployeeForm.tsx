"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { useSession } from "next-auth/react";
import FormField from "@/components/ui/FormField";
import Button from "@/components/ui/Button";
import { ApiError } from "@/lib/api";
import { createEmployee, updateEmployee, type EmployeePayload } from "@/lib/backoffice";
import type { Employee } from "@/types";

interface EmployeeFormValues {
  fullName: string;
  email: string;
  password: string;
  phone: string;
  role: "STAFF" | "MANAGER";
  position: string;
  baseSalary: string;
  hiredAt: string;
  status: "ACTIVE" | "INACTIVE";
  note: string;
}

const SELECT_CLASS =
  "w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm text-navy-900 focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100";

export default function EmployeeForm({ employee }: { employee?: Employee }) {
  const router = useRouter();
  const { data: session } = useSession();
  const [formError, setFormError] = useState<string | null>(null);

  const isEditing = Boolean(employee);

  const {
    control,
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<EmployeeFormValues>({
    defaultValues: {
      fullName: employee?.fullName ?? "",
      email: employee?.email ?? "",
      password: "",
      phone: employee?.phone ?? "",
      role: employee?.role ?? "STAFF",
      position: employee?.position ?? "",
      baseSalary: employee ? String(employee.baseSalary) : "",
      hiredAt: employee?.hiredAt ?? new Date().toISOString().slice(0, 10),
      status: employee?.status ?? "ACTIVE",
      note: employee?.note ?? "",
    },
  });

  const role = useWatch({ control, name: "role" });

  async function onSubmit(values: EmployeeFormValues) {
    setFormError(null);
    if (!session?.accessToken) {
      setFormError("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
      return;
    }

    const payload: EmployeePayload = {
      fullName: values.fullName.trim(),
      email: values.email.trim().toLowerCase(),
      // Khi sửa, để trống ô mật khẩu nghĩa là giữ nguyên mật khẩu cũ.
      password: values.password.trim() || undefined,
      phone: values.phone.trim() || undefined,
      role: values.role,
      position: values.position.trim(),
      baseSalary: Number(values.baseSalary),
      hiredAt: values.hiredAt || undefined,
      status: values.status,
      note: values.note.trim() || undefined,
    };

    try {
      if (employee) {
        await updateEmployee(employee.id, payload, session.accessToken);
      } else {
        await createEmployee(payload, session.accessToken);
      }
      router.push("/admin/employees");
      router.refresh();
    } catch (e) {
      setFormError(e instanceof ApiError ? e.message : "Lưu thất bại, vui lòng thử lại");
    }
  }

  return (
    <form onSubmit={handleSubmit(onSubmit)} className="max-w-2xl space-y-5">
      {/* ---------------------------- Tài khoản ---------------------------- */}
      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-1 text-sm font-semibold text-navy-900">Tài khoản đăng nhập</h2>
        <p className="mb-4 text-xs text-navy-500">
          {isEditing
            ? "Nhân viên dùng email này để đăng nhập tại /admin/login."
            : "Hệ thống sẽ mở tài khoản đăng nhập cho nhân viên tại /admin/login."}
        </p>
        <div className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <FormField
              label="Họ và tên"
              placeholder="VD: Trần Văn Nam"
              error={errors.fullName?.message}
              {...register("fullName", { required: "Vui lòng nhập họ tên" })}
            />
            <FormField
              label="Số điện thoại"
              placeholder="0912345678"
              inputMode="tel"
              error={errors.phone?.message}
              {...register("phone", {
                pattern: {
                  value: /^$|^0\d{9,10}$/,
                  message: "Số điện thoại phải gồm 10-11 số và bắt đầu bằng 0",
                },
              })}
            />
          </div>

          <FormField
            label="Email đăng nhập"
            type="email"
            placeholder="nhanvien@taphoa.vn"
            error={errors.email?.message}
            {...register("email", { required: "Vui lòng nhập email" })}
          />

          <FormField
            label={isEditing ? "Đặt lại mật khẩu (để trống nếu không đổi)" : "Mật khẩu"}
            type="password"
            autoComplete="new-password"
            placeholder={isEditing ? "Bỏ trống để giữ mật khẩu hiện tại" : "Tối thiểu 8 ký tự"}
            error={errors.password?.message}
            {...register("password", {
              required: isEditing ? false : "Vui lòng đặt mật khẩu cho nhân viên mới",
              minLength: { value: 8, message: "Mật khẩu phải từ 8 ký tự" },
            })}
          />
          {isEditing && (
            <p className="-mt-2 text-xs text-navy-500">
              Đổi mật khẩu ở đây sẽ đăng xuất nhân viên khỏi mọi thiết bị đang dùng.
            </p>
          )}
        </div>
      </div>

      {/* ------------------------- Vai trò & lương ------------------------- */}
      <div className="rounded-xl border border-navy-100 bg-white p-5">
        <h2 className="mb-4 text-sm font-semibold text-navy-900">Công việc</h2>
        <div className="space-y-4">
          <div>
            <label htmlFor="role" className="mb-1.5 block text-sm font-medium text-navy-800">
              Vai trò
            </label>
            <select id="role" className={SELECT_CLASS} {...register("role")}>
              <option value="STAFF">Nhân viên</option>
              <option value="MANAGER">Quản lý</option>
            </select>
            <p className="mt-1.5 text-xs text-navy-500">
              {role === "MANAGER"
                ? "Quản lý: nhân sự và lương, thống kê doanh số và lợi nhuận, nhà cung cấp, phiếu nhập, sản phẩm, xem tồn kho."
                : "Nhân viên: bán hàng tại quầy, xem tồn kho, quản lý hoá đơn."}
            </p>
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <FormField
              label="Chức vụ"
              placeholder="VD: Nhân viên bán hàng"
              error={errors.position?.message}
              {...register("position", { required: "Vui lòng nhập chức vụ" })}
            />
            <FormField
              label="Lương cơ bản (đ/tháng)"
              type="number"
              min={0}
              step={100000}
              placeholder="7000000"
              error={errors.baseSalary?.message}
              {...register("baseSalary", {
                required: "Vui lòng nhập lương cơ bản",
                min: { value: 0, message: "Lương không được âm" },
              })}
            />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <FormField
              label="Ngày vào làm"
              type="date"
              error={errors.hiredAt?.message}
              {...register("hiredAt")}
            />
            <div>
              <label htmlFor="status" className="mb-1.5 block text-sm font-medium text-navy-800">
                Trạng thái
              </label>
              <select id="status" className={SELECT_CLASS} {...register("status")}>
                <option value="ACTIVE">Đang làm việc</option>
                <option value="INACTIVE">Đã nghỉ việc</option>
              </select>
            </div>
          </div>

          <div>
            <label htmlFor="note" className="mb-1.5 block text-sm font-medium text-navy-800">
              Ghi chú
            </label>
            <textarea
              id="note"
              rows={3}
              placeholder="Ca làm việc, ghi chú nội bộ..."
              className="w-full rounded-lg border border-navy-200 px-3 py-2.5 text-sm text-navy-900 placeholder:text-navy-400 focus:border-navy-400 focus:outline-none focus:ring-2 focus:ring-navy-100"
              {...register("note")}
            />
          </div>
        </div>
      </div>

      {formError && (
        <div className="rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">{formError}</div>
      )}

      <div className="flex gap-3">
        <Button type="submit" variant="gold" isLoading={isSubmitting}>
          {employee ? "Lưu thay đổi" : "Thêm nhân viên"}
        </Button>
        <Button type="button" variant="outline" onClick={() => router.back()}>
          Huỷ
        </Button>
      </div>
    </form>
  );
}
