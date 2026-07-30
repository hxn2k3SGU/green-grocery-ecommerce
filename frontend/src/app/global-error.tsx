"use client";

export default function GlobalError({ reset }: { error: Error & { digest?: string }; reset: () => void }) {
  return (
    <html lang="vi">
      <body className="flex min-h-screen flex-col items-center justify-center bg-white px-4 text-center font-sans">
        <h1 className="text-xl font-bold text-navy-900">Đã có lỗi nghiêm trọng xảy ra</h1>
        <p className="mt-2 text-sm text-navy-500">Vui lòng tải lại trang.</p>
        <button
          onClick={() => reset()}
          className="mt-6 rounded-lg bg-gold-500 px-6 py-2.5 text-sm font-semibold text-navy-900 hover:bg-gold-600"
        >
          Tải lại
        </button>
      </body>
    </html>
  );
}
