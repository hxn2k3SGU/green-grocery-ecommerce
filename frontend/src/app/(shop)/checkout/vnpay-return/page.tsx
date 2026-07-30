import Link from "next/link";
import { CheckCircle2, XCircle } from "lucide-react";
import Button from "@/components/ui/Button";
import { confirmVnpayReturn } from "@/lib/payments";
import type { SearchParams } from "@/lib/queryString";

interface VnpayReturnPageProps {
  searchParams: Promise<SearchParams>;
}

export default async function VnpayReturnPage({ searchParams }: VnpayReturnPageProps) {
  const sp = await searchParams;

  const query = new URLSearchParams();
  for (const [key, value] of Object.entries(sp)) {
    if (typeof value === "string") query.set(key, value);
  }

  const result = query.size > 0
    ? await confirmVnpayReturn(query.toString()).catch(() => ({
        success: false,
        orderCode: query.get("vnp_TxnRef"),
        message: "Không thể xác nhận kết quả thanh toán. Vui lòng kiểm tra lại trong lịch sử đơn hàng.",
      }))
    : { success: false, orderCode: null, message: "Thiếu thông tin giao dịch." };

  return (
    <div className="mx-auto flex min-h-[60vh] max-w-md flex-col items-center justify-center px-4 py-16 text-center">
      {result.success ? (
        <CheckCircle2 className="h-16 w-16 text-green-600" />
      ) : (
        <XCircle className="h-16 w-16 text-red-500" />
      )}

      <h1 className="mt-4 text-xl font-bold text-navy-900">
        {result.success ? "Thanh toán thành công" : "Thanh toán không thành công"}
      </h1>
      <p className="mt-2 text-sm text-navy-500">{result.message}</p>
      {result.orderCode && (
        <p className="mt-1 text-sm text-navy-600">
          Mã đơn hàng: <span className="font-semibold text-navy-900">{result.orderCode}</span>
        </p>
      )}

      <div className="mt-6 flex gap-3">
        <Link href="/orders">
          <Button variant="gold">Xem đơn hàng của tôi</Button>
        </Link>
        <Link href="/products">
          <Button variant="outline">Tiếp tục mua sắm</Button>
        </Link>
      </div>
    </div>
  );
}
