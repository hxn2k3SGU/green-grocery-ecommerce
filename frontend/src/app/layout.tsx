import type { Metadata } from "next";
import { Be_Vietnam_Pro } from "next/font/google";
import Providers from "@/components/Providers";
import "./globals.css";

const beVietnamPro = Be_Vietnam_Pro({
  variable: "--font-body",
  subsets: ["latin", "vietnamese"],
  weight: ["400", "500", "600", "700", "800"],
});

export const metadata: Metadata = {
  metadataBase: new URL(process.env.NEXT_PUBLIC_SITE_URL ?? "http://localhost:3000"),
  title: {
    default: "Tạp Hóa Xanh Online | Cửa hàng tạp hóa trực tuyến",
    template: "%s | Tạp Hóa Xanh Online",
  },
  description:
    "Cửa hàng tạp hóa trực tuyến: đồ uống, bánh kẹo, gia vị, đồ gia dụng... giao hàng nhanh, giá tốt mỗi ngày.",
  keywords: ["tạp hóa", "siêu thị online", "mua sắm trực tuyến", "cửa hàng tạp hóa"],
  openGraph: {
    type: "website",
    locale: "vi_VN",
    siteName: "Tạp Hóa Xanh Online",
    title: "Tạp Hóa Xanh Online | Cửa hàng tạp hóa trực tuyến",
    description:
      "Cửa hàng tạp hóa trực tuyến: đồ uống, bánh kẹo, gia vị, đồ gia dụng... giao hàng nhanh, giá tốt mỗi ngày.",
  },
  twitter: {
    card: "summary_large_image",
    title: "Tạp Hóa Xanh Online",
    description: "Cửa hàng tạp hóa trực tuyến — giao hàng nhanh, giá tốt mỗi ngày.",
  },
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html lang="vi" className={`${beVietnamPro.variable} h-full antialiased`} suppressHydrationWarning>
      <body className="min-h-full flex flex-col font-sans bg-white text-navy-900" suppressHydrationWarning>
        <Providers>{children}</Providers>
      </body>
    </html>
  );
}
