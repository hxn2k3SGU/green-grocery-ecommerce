import Link from "next/link";
import { SearchX } from "lucide-react";
import Button from "@/components/ui/Button";

export default function ShopNotFound() {
  return (
    <div className="mx-auto flex min-h-[60vh] max-w-md flex-col items-center justify-center px-4 text-center">
      <SearchX className="h-14 w-14 text-navy-200" />
      <h1 className="mt-4 text-xl font-bold text-navy-900">Không tìm thấy trang</h1>
      <p className="mt-2 text-sm text-navy-500">
        Trang bạn tìm không tồn tại hoặc đã bị xóa.
      </p>
      <div className="mt-6 flex gap-3">
        <Link href="/">
          <Button variant="gold">Về trang chủ</Button>
        </Link>
        <Link href="/products">
          <Button variant="outline">Xem sản phẩm</Button>
        </Link>
      </div>
    </div>
  );
}
