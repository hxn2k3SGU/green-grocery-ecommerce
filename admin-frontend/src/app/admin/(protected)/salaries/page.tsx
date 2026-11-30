import type { Metadata } from "next";
import { auth } from "@/auth";
import { getSalaries } from "@/lib/backoffice";
import SalaryTable from "@/components/admin/SalaryTable";

export const metadata: Metadata = { title: "Bảng lương nhân viên" };

const MONTHS = Array.from({ length: 12 }, (_, i) => i + 1);

export default async function SalariesPage({
  searchParams,
}: {
  searchParams: Promise<{ year?: string; month?: string }>;
}) {
  const params = await searchParams;
  const session = await auth();
  if (!session?.accessToken) return null;

  // Mặc định xem tháng hiện tại.
  const now = new Date();
  const year = Number(params.year) || now.getFullYear();
  const month = Number(params.month) || now.getMonth() + 1;

  const result = await getSalaries(session.accessToken, { year, month, size: 200 });
  const years = [now.getFullYear() + 1, now.getFullYear(), now.getFullYear() - 1, now.getFullYear() - 2];

  return (
    <div>
      <div className="mb-6">
        <h1 className="text-xl font-bold text-navy-900">Bảng lương nhân viên</h1>
        <p className="mt-1 text-sm text-navy-500">
          Lương cơ bản được chụp lại lúc lập bảng, nên tăng lương về sau không làm đổi số của tháng đã chốt.
        </p>
      </div>

      <form className="mb-5 flex flex-wrap items-end gap-3">
        <div>
          <label htmlFor="month" className="mb-1.5 block text-xs font-medium text-navy-600">
            Tháng
          </label>
          <select
            id="month"
            name="month"
            defaultValue={month}
            className="rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900"
          >
            {MONTHS.map((m) => (
              <option key={m} value={m}>
                Tháng {m}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label htmlFor="year" className="mb-1.5 block text-xs font-medium text-navy-600">
            Năm
          </label>
          <select
            id="year"
            name="year"
            defaultValue={year}
            className="rounded-lg border border-navy-200 px-3 py-2 text-sm outline-none focus:border-navy-900"
          >
            {years.map((y) => (
              <option key={y} value={y}>
                {y}
              </option>
            ))}
          </select>
        </div>
        <button
          type="submit"
          className="rounded-lg bg-navy-900 px-4 py-2 text-sm font-medium text-white hover:bg-navy-800"
        >
          Xem
        </button>
      </form>

      <SalaryTable salaries={result.items} year={year} month={month} />
    </div>
  );
}
