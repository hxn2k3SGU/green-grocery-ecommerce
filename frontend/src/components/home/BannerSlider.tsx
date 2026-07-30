"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { cn } from "@/lib/utils";

interface Slide {
  title: string;
  subtitle: string;
  cta: string;
  href: string;
  gradient: string;
}

const SLIDES: Slide[] = [
  {
    title: "Ưu đãi tuần này",
    subtitle: "Giảm đến 15% cho hàng trăm sản phẩm tạp hóa thiết yếu",
    cta: "Mua ngay",
    href: "/products",
    gradient: "from-navy-900 via-navy-800 to-navy-700",
  },
  {
    title: "Thực phẩm khô & gạo ngon",
    subtitle: "Gạo ST25, mì Hảo Hảo, đồ hộp... giá tốt mỗi ngày",
    cta: "Khám phá",
    href: "/products?category=thuc-pham-kho",
    gradient: "from-navy-800 via-navy-700 to-gold-700",
  },
  {
    title: "Giao hàng tận nơi",
    subtitle: "Đặt hàng online, nhận hàng nhanh chóng tận cửa nhà bạn",
    cta: "Xem sản phẩm",
    href: "/products",
    gradient: "from-navy-900 via-navy-800 to-navy-900",
  },
];

export default function BannerSlider() {
  const [index, setIndex] = useState(0);

  useEffect(() => {
    const timer = setInterval(() => {
      setIndex((i) => (i + 1) % SLIDES.length);
    }, 5000);
    return () => clearInterval(timer);
  }, []);

  const slide = SLIDES[index];

  return (
    <div className="relative overflow-hidden rounded-2xl">
      <div
        className={cn(
          "flex min-h-[220px] flex-col justify-center gap-4 bg-gradient-to-br px-6 py-10 sm:min-h-[320px] sm:px-12",
          slide.gradient
        )}
      >
        <h2 className="max-w-xl text-2xl font-extrabold text-white sm:text-4xl">{slide.title}</h2>
        <p className="max-w-md text-sm text-navy-100 sm:text-base">{slide.subtitle}</p>
        <Link
          href={slide.href}
          className="w-fit rounded-full bg-gold-500 px-6 py-2.5 text-sm font-semibold text-navy-900 transition-colors hover:bg-gold-400"
        >
          {slide.cta}
        </Link>
      </div>

      <button
        aria-label="Trước"
        onClick={() => setIndex((i) => (i - 1 + SLIDES.length) % SLIDES.length)}
        className="absolute left-3 top-1/2 -translate-y-1/2 rounded-full bg-white/20 p-1.5 text-white backdrop-blur hover:bg-white/30"
      >
        <ChevronLeft className="h-5 w-5" />
      </button>
      <button
        aria-label="Sau"
        onClick={() => setIndex((i) => (i + 1) % SLIDES.length)}
        className="absolute right-3 top-1/2 -translate-y-1/2 rounded-full bg-white/20 p-1.5 text-white backdrop-blur hover:bg-white/30"
      >
        <ChevronRight className="h-5 w-5" />
      </button>

      <div className="absolute bottom-4 left-1/2 flex -translate-x-1/2 gap-2">
        {SLIDES.map((s, i) => (
          <button
            key={s.title}
            aria-label={`Slide ${i + 1}`}
            onClick={() => setIndex(i)}
            className={cn(
              "h-2 w-2 rounded-full transition-all",
              i === index ? "w-6 bg-gold-400" : "bg-white/50"
            )}
          />
        ))}
      </div>
    </div>
  );
}
