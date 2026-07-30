import Link from "next/link";

export default function Footer() {
  return (
    <footer className="mt-16 border-t border-navy-100 bg-navy-900 text-navy-100">
      <div className="mx-auto grid max-w-7xl gap-8 px-4 py-10 sm:px-6 md:grid-cols-4 lg:px-8">
        <div>
          <p className="text-lg font-extrabold text-white">
            Tạp Hóa <span className="text-gold-400">Xanh</span>
          </p>
          <p className="mt-2 text-sm text-navy-300">
            Cửa hàng tạp hóa trực tuyến — giao hàng nhanh, giá tốt mỗi ngày.
          </p>
        </div>

        <div>
          <p className="text-sm font-semibold text-white">Về chúng tôi</p>
          <ul className="mt-3 space-y-2 text-sm text-navy-300">
            <li><Link href="/products" className="hover:text-white">Tất cả sản phẩm</Link></li>
            <li><Link href="/orders" className="hover:text-white">Tra cứu đơn hàng</Link></li>
          </ul>
        </div>

        <div>
          <p className="text-sm font-semibold text-white">Hỗ trợ khách hàng</p>
          <ul className="mt-3 space-y-2 text-sm text-navy-300">
            <li>Hotline: 1900 1234</li>
            <li>Email: hotro@taphoaxanh.vn</li>
            <li>8:00 - 21:00, tất cả các ngày</li>
          </ul>
        </div>

        <div>
          <p className="text-sm font-semibold text-white">Địa chỉ</p>
          <p className="mt-3 text-sm text-navy-300">
            123 Đường Nguyễn Văn Linh, Quận 7, TP. Hồ Chí Minh
          </p>
        </div>
      </div>

      <div className="border-t border-navy-800 py-4 text-center text-xs text-navy-400">
        © {new Date().getFullYear()} Tạp Hóa Xanh Online. Đây là dự án demo.
      </div>
    </footer>
  );
}
