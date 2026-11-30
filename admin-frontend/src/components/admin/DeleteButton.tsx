"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { useSession } from "next-auth/react";
import { Loader2, Trash2 } from "lucide-react";
import { deleteProduct, deleteCategory } from "@/lib/admin";
import { deleteCoupon } from "@/lib/coupons";
import {
  deleteEmployee,
  deleteOrder,
  deletePurchase,
  deleteSalary,
  deleteSupplier,
} from "@/lib/backoffice";

type DeletableResource =
  | "products"
  | "categories"
  | "coupons"
  | "suppliers"
  | "employees"
  | "salaries"
  | "purchases"
  | "orders";

interface DeleteButtonProps {
  resource: DeletableResource;
  id: number;
  confirmMessage: string;
}

const DELETE_FN: Record<DeletableResource, (id: number, token: string) => Promise<void>> = {
  products: deleteProduct,
  categories: deleteCategory,
  coupons: deleteCoupon,
  suppliers: deleteSupplier,
  employees: deleteEmployee,
  salaries: deleteSalary,
  purchases: deletePurchase,
  orders: deleteOrder,
};

export default function DeleteButton({ resource, id, confirmMessage }: DeleteButtonProps) {
  const { data: session } = useSession();
  const router = useRouter();
  const [isDeleting, setIsDeleting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleClick() {
    if (!session?.accessToken) return;
    if (!window.confirm(confirmMessage)) return;

    setIsDeleting(true);
    setError(null);
    try {
      await DELETE_FN[resource](id, session.accessToken);
      router.refresh();
    } catch (err) {
      // Máy chủ từ chối xoá kèm lý do cụ thể (còn dữ liệu liên quan, sai trạng thái...).
      // Hiện nguyên văn để người dùng biết phải làm gì thay vì chỉ thấy "Xóa thất bại".
      setError(err instanceof Error ? err.message : "Xóa thất bại");
      setIsDeleting(false);
    }
  }

  return (
    <div className="inline-flex items-center gap-2">
      <button
        onClick={handleClick}
        disabled={isDeleting}
        aria-label="Xóa"
        className="rounded-md p-1.5 text-navy-400 hover:bg-red-50 hover:text-red-600 disabled:opacity-50"
      >
        {isDeleting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Trash2 className="h-4 w-4" />}
      </button>
      {error && <span className="max-w-[16rem] text-xs text-red-600">{error}</span>}
    </div>
  );
}
