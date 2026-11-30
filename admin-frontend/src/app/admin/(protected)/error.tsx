"use client";

import { useEffect } from "react";
import { AlertTriangle } from "lucide-react";
import Button from "@/components/ui/Button";

export default function AdminError({ error, reset }: { error: Error & { digest?: string }; reset: () => void }) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <div className="flex min-h-[50vh] flex-col items-center justify-center text-center">
      <AlertTriangle className="h-12 w-12 text-red-500" />
      <h1 className="mt-4 text-lg font-bold text-navy-900">Đã có lỗi xảy ra</h1>
      <p className="mt-2 text-sm text-navy-500">Không thể tải dữ liệu quản trị.</p>
      <Button variant="gold" className="mt-6" onClick={() => reset()}>Thử lại</Button>
    </div>
  );
}
