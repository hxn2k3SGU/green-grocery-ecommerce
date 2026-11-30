import type { Metadata } from "next";
import PosTerminal from "@/components/admin/PosTerminal";

export const metadata: Metadata = { title: "Bán hàng tại quầy" };

export default function PosPage() {
  return (
    <div>
      <div className="mb-6">
        <h1 className="text-xl font-bold text-navy-900">Bán hàng tại quầy</h1>
        <p className="mt-1 text-sm text-navy-500">
          Chọn sản phẩm, nhập số lượng rồi bấm thanh toán. Tồn kho trừ ngay khi lưu hoá đơn.
        </p>
      </div>
      <PosTerminal />
    </div>
  );
}
