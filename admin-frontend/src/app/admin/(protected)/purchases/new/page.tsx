import type { Metadata } from "next";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import { auth } from "@/auth";
import { getActiveSuppliers } from "@/lib/backoffice";
import { getAdminProducts } from "@/lib/admin";
import PurchaseForm from "@/components/admin/PurchaseForm";
import Button from "@/components/ui/Button";

export const metadata: Metadata = { title: "Lập phiếu nhập hàng" };

export default async function NewPurchasePage() {
  const session = await auth();
  if (!session?.accessToken) return null;

  const [suppliers, products] = await Promise.all([
    getActiveSuppliers(session.accessToken),
    getAdminProducts(session.accessToken, undefined, 0, 500),
  ]);

  return (
    <div>
      <Link
        href="/admin/purchases"
        className="mb-4 inline-flex items-center gap-1 text-sm text-navy-500 hover:text-navy-900"
      >
        <ArrowLeft className="h-4 w-4" /> Quay lại danh sách
      </Link>
      <h1 className="mb-6 text-xl font-bold text-navy-900">Lập phiếu nhập hàng</h1>

      {suppliers.length === 0 ? (
        <div className="max-w-xl rounded-xl border border-dashed border-navy-200 p-8 text-center">
          <p className="text-navy-600">Chưa có nhà cung cấp nào đang hợp tác.</p>
          <p className="mt-1 text-sm text-navy-500">
            Cần thêm nhà cung cấp trước khi lập phiếu nhập.
          </p>
          <Link href="/admin/suppliers/new" className="mt-4 inline-block">
            <Button variant="gold">Thêm nhà cung cấp</Button>
          </Link>
        </div>
      ) : (
        <PurchaseForm suppliers={suppliers} products={products.items} />
      )}
    </div>
  );
}
