"use client";

import { useRouter } from "next/navigation";
import { useState } from "react";
import { useSession } from "next-auth/react";
import { AlertCircle, Check, Loader2, Sparkles, Trash2, Wallet } from "lucide-react";
import Button from "@/components/ui/Button";
import { generateSalaries, paySalary, updateSalary, deleteSalary } from "@/lib/backoffice";
import { formatCurrency } from "@/lib/utils";
import type { SalaryPayment } from "@/types";

interface Props {
  salaries: SalaryPayment[];
  year: number;
  month: number;
}

/**
 * Bảng lương của một tháng.
 *
 * <p>Thưởng và khấu trừ sửa trực tiếp trên bảng — quản lý thường điều chỉnh cả
 * loạt cùng lúc, bắt mở từng trang riêng sẽ rất mất công. Dòng đã trả lương thì
 * khoá lại, vì con số phải khớp với tiền đã chi thật.
 */
export default function SalaryTable({ salaries, year, month }: Props) {
  const router = useRouter();
  const { data: session } = useSession();
  const token = session?.accessToken;

  const [busyId, setBusyId] = useState<number | null>(null);
  const [isGenerating, setIsGenerating] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [drafts, setDrafts] = useState<Record<number, { bonus: string; deduction: string }>>({});

  const totalNet = salaries.reduce((sum, s) => sum + s.netAmount, 0);
  const totalPaid = salaries.filter((s) => s.status === "PAID").reduce((sum, s) => sum + s.netAmount, 0);

  function draftOf(salary: SalaryPayment) {
    return drafts[salary.id] ?? { bonus: String(salary.bonus), deduction: String(salary.deduction) };
  }

  function setDraft(id: number, patch: Partial<{ bonus: string; deduction: string }>) {
    setDrafts((prev) => ({
      ...prev,
      [id]: { ...(prev[id] ?? { bonus: "0", deduction: "0" }), ...patch },
    }));
  }

  async function run(id: number, action: () => Promise<unknown>) {
    if (!token) return;
    setBusyId(id);
    setError(null);
    try {
      await action();
      setDrafts((prev) => {
        const next = { ...prev };
        delete next[id];
        return next;
      });
      router.refresh();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Thao tác thất bại");
    } finally {
      setBusyId(null);
    }
  }

  async function handleGenerate() {
    if (!token) return;
    setIsGenerating(true);
    setError(null);
    try {
      await generateSalaries(year, month, token);
      router.refresh();
    } catch (e) {
      setError(e instanceof Error ? e.message : "Không lập được bảng lương");
    } finally {
      setIsGenerating(false);
    }
  }

  return (
    <div>
      <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
        <div className="flex gap-6 text-sm">
          <div>
            <p className="text-xs text-navy-500">Tổng quỹ lương tháng {month}/{year}</p>
            <p className="text-lg font-bold text-navy-900">{formatCurrency(totalNet)}</p>
          </div>
          <div>
            <p className="text-xs text-navy-500">Đã chi</p>
            <p className="text-lg font-bold text-green-700">{formatCurrency(totalPaid)}</p>
          </div>
        </div>
        <Button variant="gold" onClick={handleGenerate} isLoading={isGenerating}>
          <Sparkles className="h-4 w-4" /> Lập bảng lương tháng {month}/{year}
        </Button>
      </div>

      {error && (
        <div className="mb-4 flex items-start gap-2 rounded-lg bg-red-50 px-4 py-3 text-sm text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
          <p>{error}</p>
        </div>
      )}

      {salaries.length === 0 ? (
        <div className="flex flex-col items-center gap-3 rounded-xl border border-dashed border-navy-200 py-20 text-center">
          <Wallet className="h-12 w-12 text-navy-200" />
          <p className="text-navy-500">
            Chưa có bảng lương cho tháng {month}/{year}.
          </p>
          <p className="text-sm text-navy-400">
            Bấm &ldquo;Lập bảng lương&rdquo; để tạo cho toàn bộ nhân viên đang làm việc.
          </p>
        </div>
      ) : (
        <div className="overflow-x-auto rounded-xl border border-navy-100 bg-white">
          <table className="w-full text-sm">
            <thead className="border-b border-navy-100 bg-navy-50/50 text-left text-xs uppercase text-navy-500">
              <tr>
                <th className="px-4 py-3">Nhân viên</th>
                <th className="px-4 py-3 text-right">Lương cơ bản</th>
                <th className="px-4 py-3 text-right">Thưởng</th>
                <th className="px-4 py-3 text-right">Khấu trừ</th>
                <th className="px-4 py-3 text-right">Thực lĩnh</th>
                <th className="px-4 py-3">Trạng thái</th>
                <th className="px-4 py-3 text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-navy-100">
              {salaries.map((s) => {
                const locked = s.status === "PAID";
                const draft = draftOf(s);
                const changed =
                  Number(draft.bonus || 0) !== s.bonus || Number(draft.deduction || 0) !== s.deduction;
                const busy = busyId === s.id;

                return (
                  <tr key={s.id}>
                    <td className="px-4 py-3">
                      <p className="font-medium text-navy-900">{s.employeeName}</p>
                      <p className="mt-0.5 text-xs text-navy-400">
                        {s.employeeCode} · {s.position}
                      </p>
                    </td>
                    <td className="px-4 py-3 text-right text-navy-700">{formatCurrency(s.baseSalary)}</td>
                    <td className="px-4 py-3 text-right">
                      {locked ? (
                        <span className="text-navy-600">{formatCurrency(s.bonus)}</span>
                      ) : (
                        <input
                          type="number"
                          min={0}
                          step={100000}
                          value={draft.bonus}
                          onChange={(e) => setDraft(s.id, { bonus: e.target.value })}
                          className="w-28 rounded-md border border-navy-200 px-2 py-1 text-right text-sm outline-none focus:border-navy-900"
                        />
                      )}
                    </td>
                    <td className="px-4 py-3 text-right">
                      {locked ? (
                        <span className="text-navy-600">{formatCurrency(s.deduction)}</span>
                      ) : (
                        <input
                          type="number"
                          min={0}
                          step={100000}
                          value={draft.deduction}
                          onChange={(e) => setDraft(s.id, { deduction: e.target.value })}
                          className="w-28 rounded-md border border-navy-200 px-2 py-1 text-right text-sm outline-none focus:border-navy-900"
                        />
                      )}
                    </td>
                    <td className="px-4 py-3 text-right font-bold text-navy-900">
                      {formatCurrency(s.netAmount)}
                    </td>
                    <td className="px-4 py-3">
                      {locked ? (
                        <span className="rounded-full bg-green-100 px-2 py-1 text-xs font-medium text-green-700">
                          Đã trả
                        </span>
                      ) : (
                        <span className="rounded-full bg-amber-100 px-2 py-1 text-xs font-medium text-amber-700">
                          Chưa trả
                        </span>
                      )}
                    </td>
                    <td className="px-4 py-3">
                      <div className="flex items-center justify-end gap-2">
                        {busy && <Loader2 className="h-4 w-4 animate-spin text-navy-400" />}

                        {!locked && changed && (
                          <button
                            onClick={() =>
                              run(s.id, () =>
                                updateSalary(
                                  s.id,
                                  {
                                    employeeId: s.employeeId,
                                    periodMonth: s.periodMonth,
                                    periodYear: s.periodYear,
                                    bonus: Number(draft.bonus || 0),
                                    deduction: Number(draft.deduction || 0),
                                    note: s.note ?? undefined,
                                  },
                                  token!
                                )
                              )
                            }
                            disabled={busy}
                            className="rounded-md bg-navy-900 px-2.5 py-1 text-xs font-medium text-white hover:bg-navy-800 disabled:opacity-50"
                          >
                            Lưu
                          </button>
                        )}

                        {!locked && !changed && (
                          <button
                            onClick={() => run(s.id, () => paySalary(s.id, token!))}
                            disabled={busy}
                            className="inline-flex items-center gap-1 rounded-md bg-green-600 px-2.5 py-1 text-xs font-medium text-white hover:bg-green-700 disabled:opacity-50"
                          >
                            <Check className="h-3.5 w-3.5" /> Đã trả
                          </button>
                        )}

                        {!locked && (
                          <button
                            onClick={() => {
                              if (window.confirm(`Xoá bảng lương của ${s.employeeName}?`)) {
                                run(s.id, () => deleteSalary(s.id, token!));
                              }
                            }}
                            disabled={busy}
                            aria-label="Xoá"
                            className="rounded-md p-1.5 text-navy-400 hover:bg-red-50 hover:text-red-600 disabled:opacity-50"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      <p className="mt-3 text-xs text-navy-400">
        Bảng lương đã trả sẽ bị khoá để sổ sách luôn khớp với tiền thực chi. Quỹ lương đã chi
        được trừ vào lợi nhuận ròng ở trang Thống kê doanh số.
      </p>
    </div>
  );
}
