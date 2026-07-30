"use client";

import { useEffect } from "react";
import Link from "next/link";
import { AlertTriangle } from "lucide-react";
import Button from "@/components/ui/Button";

export default function ShopError({ error, reset }: { error: Error & { digest?: string }; reset: () => void }) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <div className="mx-auto flex min-h-[60vh] max-w-md flex-col items-center justify-center px-4 text-center">
      <AlertTriangle className="h-14 w-14 text-red-500" />
      <h1 className="mt-4 text-xl font-bold text-navy-900">Đã có lỗi xảy ra</h1>
      <p className="mt-2 text-sm text-navy-500">
        Rất tiếc, đã có lỗi khi tải trang này. Vui lòng thử lại hoặc quay về trang chủ.
      </p>
      <div className="mt-6 flex gap-3">
        <Button variant="gold" onClick={() => reset()}>Thử lại</Button>
        <Link href="/">
          <Button variant="outline">Về trang chủ</Button>
        </Link>
      </div>
    </div>
  );
}
