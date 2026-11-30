import Link from "next/link";
import { CheckCircle2, XCircle } from "lucide-react";
import Button from "@/components/ui/Button";
import { confirmVnpayReturn } from "@/lib/payments";
import type { SearchParams } from "@/lib/queryString";

interface PosVnpayReturnPageProps {
  searchParams: Promise<SearchParams>;
}

export default async function PosVnpayReturnPage({ searchParams }: PosVnpayReturnPageProps) {
  const sp = await searchParams;
  const query = new URLSearchParams();

  for (const [key, value] of Object.entries(sp)) {
    if (typeof value === "string") query.set(key, value);
  }

  const result = query.size > 0
    ? await confirmVnpayReturn(query.toString()).catch(() => ({
        success: false,
        orderCode: query.get("vnp_TxnRef"),
        message: "Không thể xác nhận kết quả thanh toán. Vui lòng kiểm tra lại trong danh sách hoá đơn.",
      }))
    : { success: false, orderCode: null, message: "Thiếu thông tin giao dịch." };

  return (
    <div className="mx-auto flex min-h-[60vh] max-w-md flex-col items-center justify-center text-center">
      {result.success ? (
        <CheckCircle2 className="h-16 w-16 text-green-600" />
      ) : (
        <XCircle className="h-16 w-16 text-red-500" />
      )}

      <h1 className="mt-4 text-xl font-bold text-navy-900">
        {result.success ? "Thanh toán VNPay thành công" : "Thanh toán VNPay không thành công"}
      </h1>
      <p className="mt-2 text-sm text-navy-500">{result.message}</p>
      {result.orderCode && (
        <p className="mt-1 text-sm text-navy-600">
          Mã hoá đơn: <span className="font-mono font-semibold text-navy-900">{result.orderCode}</span>
        </p>
      )}

      <div className="mt-6 flex gap-3">
        <Link href="/admin/pos">
          <Button variant="gold">Bán đơn tiếp theo</Button>
        </Link>
        <Link href="/admin/orders?channel=POS">
          <Button variant="outline">Xem hoá đơn</Button>
        </Link>
      </div>
    </div>
  );
}
