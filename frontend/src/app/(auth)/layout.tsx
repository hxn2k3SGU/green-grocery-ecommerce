/**
 * Layout tối giản cho các trang "chặn luồng" như /change-password.
 * Cố tình KHÔNG dùng Header/Footer của cửa hàng: người dùng đang bị buộc đổi
 * mật khẩu không nên thấy các liên kết điều hướng mà họ chưa được phép bấm vào.
 */
export default function AuthLayout({ children }: { children: React.ReactNode }) {
  return (
    <main className="flex flex-1 flex-col bg-navy-50/50">
      <div className="border-b border-navy-100 bg-white">
        <div className="mx-auto max-w-3xl px-4 py-4 sm:px-6">
          <span className="text-lg font-extrabold tracking-tight text-navy-900">
            Tạp Hóa <span className="text-gold-500">Xanh</span>
          </span>
        </div>
      </div>
      <div className="flex flex-1 items-center justify-center px-4 py-10 sm:px-6">{children}</div>
    </main>
  );
}
