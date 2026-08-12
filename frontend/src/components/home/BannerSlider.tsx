"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import {
  ArrowRight,
  BadgePercent,
  ChevronLeft,
  ChevronRight,
  Clock3,
  PackageCheck,
  ShieldCheck,
  ShoppingBasket,
  Sparkles,
  Truck,
  type LucideIcon,
} from "lucide-react";
import { cn } from "@/lib/utils";

interface Slide {
  eyebrow: string;
  title: string;
  highlight: string;
  subtitle: string;
  cta: string;
  href: string;
  gradient: string;
  glow: string;
  icon: LucideIcon;
  cardIcon: LucideIcon;
  cardTitle: string;
  cardValue: string;
  cardNote: string;
}

const SLIDE_DURATION = 6000;

const SLIDES: Slide[] = [
  {
    eyebrow: "Ưu đãi nổi bật tuần này",
    title: "Mua sắm thông minh,",
    highlight: "tiết kiệm mỗi ngày",
    subtitle: "Hàng trăm sản phẩm thiết yếu chính hãng với mức giá tốt dành riêng cho gia đình bạn.",
    cta: "Săn ưu đãi ngay",
    href: "/products",
    gradient: "from-[#071d37] via-navy-900 to-[#174365]",
    glow: "bg-gold-400",
    icon: Sparkles,
    cardIcon: BadgePercent,
    cardTitle: "Ưu đãi đến",
    cardValue: "15%",
    cardNote: "Nhiều mặt hàng thiết yếu",
  },
  {
    eyebrow: "Gian bếp luôn đủ đầy",
    title: "Gạo ngon, mì tiện lợi,",
    highlight: "giá tốt sẵn kho",
    subtitle: "Chọn nhanh thực phẩm khô, gia vị và đồ hộp quen thuộc cho mọi bữa ăn gia đình.",
    cta: "Khám phá gian bếp",
    href: "/products?category=thuc-pham-kho",
    gradient: "from-[#10263f] via-[#183d55] to-[#7b5b16]",
    glow: "bg-amber-300",
    icon: ShoppingBasket,
    cardIcon: PackageCheck,
    cardTitle: "Danh mục",
    cardValue: "54+",
    cardNote: "Sản phẩm đã sẵn sàng",
  },
  {
    eyebrow: "Nhanh chóng và an tâm",
    title: "Đặt hàng tại nhà,",
    highlight: "giao nhanh tận cửa",
    subtitle: "Mua sắm online tiện lợi, theo dõi đơn dễ dàng và nhận hàng nhanh chóng ngay trong ngày.",
    cta: "Bắt đầu mua sắm",
    href: "/products",
    gradient: "from-[#071d37] via-[#0d3451] to-[#11605f]",
    glow: "bg-emerald-300",
    icon: Truck,
    cardIcon: Clock3,
    cardTitle: "Giao hàng",
    cardValue: "2 giờ",
    cardNote: "Nhanh chóng, tận nơi",
  },
];

export default function BannerSlider() {
  const [index, setIndex] = useState(0);
  const [paused, setPaused] = useState(false);

  useEffect(() => {
    if (paused) return;
    const timer = setInterval(() => {
      setIndex((current) => (current + 1) % SLIDES.length);
    }, SLIDE_DURATION);
    return () => clearInterval(timer);
  }, [paused]);

  const goTo = (nextIndex: number) => {
    setIndex((nextIndex + SLIDES.length) % SLIDES.length);
  };

  const slide = SLIDES[index];
  const HeroIcon = slide.icon;
  const CardIcon = slide.cardIcon;

  return (
    <section
      aria-label="Khuyến mãi nổi bật"
      aria-roledescription="carousel"
      tabIndex={0}
      onMouseEnter={() => setPaused(true)}
      onMouseLeave={() => setPaused(false)}
      onFocus={() => setPaused(true)}
      onBlur={(event) => {
        if (!event.currentTarget.contains(event.relatedTarget)) setPaused(false);
      }}
      onKeyDown={(event) => {
        if (event.key === "ArrowLeft") goTo(index - 1);
        if (event.key === "ArrowRight") goTo(index + 1);
      }}
      className="group relative isolate overflow-hidden rounded-[1.75rem] bg-navy-900 shadow-[0_24px_70px_-28px_rgba(11,37,69,0.75)] outline-none ring-gold-400 transition focus-visible:ring-2 focus-visible:ring-offset-2"
    >
      <div className={cn("absolute inset-0 bg-gradient-to-br transition-colors duration-700", slide.gradient)} />

      <div className="pointer-events-none absolute inset-0 overflow-hidden" aria-hidden="true">
        <div className={cn("absolute -right-24 -top-28 h-80 w-80 rounded-full opacity-20 blur-3xl transition-colors duration-700", slide.glow)} />
        <div className="absolute -bottom-36 left-1/3 h-72 w-72 rounded-full bg-white/10 blur-3xl" />
        <div className="absolute right-[8%] top-[12%] h-56 w-56 rounded-full border border-white/10" />
        <div className="absolute right-[11%] top-[19%] h-44 w-44 rounded-full border border-dashed border-white/15" />
        <div className="absolute inset-0 opacity-[0.06] [background-image:radial-gradient(white_1px,transparent_1px)] [background-size:22px_22px]" />
      </div>

      <div className="relative grid min-h-[410px] items-center gap-10 px-7 py-12 sm:px-12 lg:grid-cols-[1.2fr_0.8fr] lg:px-16 lg:py-14">
        <div key={`copy-${index}`} className="max-w-2xl">
          <div className="mb-5 inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3.5 py-2 text-xs font-semibold uppercase tracking-[0.16em] text-gold-200 backdrop-blur-sm">
            <HeroIcon className="h-4 w-4" />
            {slide.eyebrow}
          </div>

          <h2 className="text-3xl font-black leading-[1.08] tracking-tight text-white sm:text-5xl lg:text-[3.35rem]">
            {slide.title}
            <span className="mt-1 block text-gold-400">{slide.highlight}</span>
          </h2>

          <p className="mt-5 max-w-xl text-sm leading-7 text-navy-100 sm:text-base">
            {slide.subtitle}
          </p>

          <div className="mt-7 flex flex-wrap items-center gap-4">
            <Link
              href={slide.href}
              className="inline-flex items-center gap-2 rounded-full bg-gold-400 px-6 py-3 text-sm font-bold text-navy-950 shadow-lg shadow-black/20 transition hover:-translate-y-0.5 hover:bg-gold-300 hover:shadow-xl"
            >
              {slide.cta}
              <ArrowRight className="h-4 w-4" />
            </Link>
            <span className="inline-flex items-center gap-2 text-xs font-medium text-white/75 sm:text-sm">
              <ShieldCheck className="h-4 w-4 text-emerald-300" />
              Hàng chính hãng, nguồn gốc rõ ràng
            </span>
          </div>
        </div>

        <div key={`visual-${index}`} className="relative hidden min-h-64 lg:block" aria-hidden="true">
          <div className="absolute left-1/2 top-1/2 flex h-52 w-52 -translate-x-1/2 -translate-y-1/2 rotate-6 items-center justify-center rounded-[3rem] border border-white/20 bg-white/10 shadow-2xl backdrop-blur-md">
            <HeroIcon className="h-24 w-24 text-white/90" strokeWidth={1.35} />
          </div>

          <div className="absolute left-0 top-5 w-44 -rotate-3 rounded-2xl border border-white/20 bg-white/95 p-4 text-navy-900 shadow-xl">
            <div className="mb-3 flex h-9 w-9 items-center justify-center rounded-xl bg-gold-100 text-gold-700">
              <CardIcon className="h-5 w-5" />
            </div>
            <p className="text-xs font-medium text-navy-500">{slide.cardTitle}</p>
            <p className="mt-0.5 text-2xl font-black text-navy-900">{slide.cardValue}</p>
            <p className="mt-1 text-[11px] text-navy-500">{slide.cardNote}</p>
          </div>

          <div className="absolute bottom-1 right-0 flex items-center gap-3 rounded-2xl border border-white/20 bg-navy-950/70 px-4 py-3 text-white shadow-xl backdrop-blur-md">
            <div className="flex h-9 w-9 items-center justify-center rounded-full bg-emerald-400/20 text-emerald-300">
              <ShieldCheck className="h-5 w-5" />
            </div>
            <div>
              <p className="text-xs font-bold">Mua sắm an tâm</p>
              <p className="text-[11px] text-white/60">Thanh toán bảo mật</p>
            </div>
          </div>
        </div>
      </div>

      <button
        type="button"
        aria-label="Xem slide trước"
        onClick={() => goTo(index - 1)}
        className="absolute left-3 top-1/2 z-10 flex h-10 w-10 -translate-y-1/2 items-center justify-center rounded-full border border-white/15 bg-navy-950/35 text-white opacity-100 backdrop-blur transition hover:scale-105 hover:bg-white hover:text-navy-900 sm:left-5 lg:opacity-0 lg:group-hover:opacity-100 lg:group-focus-within:opacity-100"
      >
        <ChevronLeft className="h-5 w-5" />
      </button>
      <button
        type="button"
        aria-label="Xem slide tiếp theo"
        onClick={() => goTo(index + 1)}
        className="absolute right-3 top-1/2 z-10 flex h-10 w-10 -translate-y-1/2 items-center justify-center rounded-full border border-white/15 bg-navy-950/35 text-white opacity-100 backdrop-blur transition hover:scale-105 hover:bg-white hover:text-navy-900 sm:right-5 lg:opacity-0 lg:group-hover:opacity-100 lg:group-focus-within:opacity-100"
      >
        <ChevronRight className="h-5 w-5" />
      </button>

      <div className="absolute bottom-5 left-7 right-7 flex items-center justify-between sm:left-12 sm:right-12 lg:left-16 lg:right-16">
        <div className="flex items-center gap-2">
          {SLIDES.map((item, itemIndex) => (
            <button
              key={item.title}
              type="button"
              aria-label={`Xem slide ${itemIndex + 1}: ${item.eyebrow}`}
              aria-current={itemIndex === index ? "true" : undefined}
              onClick={() => goTo(itemIndex)}
              className={cn(
                "h-2 rounded-full transition-all duration-300",
                itemIndex === index ? "w-9 bg-gold-400" : "w-2 bg-white/40 hover:bg-white/70"
              )}
            />
          ))}
        </div>
        <span className="text-xs font-semibold tabular-nums text-white/60">
          {String(index + 1).padStart(2, "0")} / {String(SLIDES.length).padStart(2, "0")}
        </span>
      </div>

      <div
        key={`progress-${index}-${paused}`}
        className={cn("absolute bottom-0 left-0 h-1 bg-gold-400", paused ? "w-0" : "animate-[slider-progress_6s_linear_forwards]")}
      />
      <style jsx>{`
        @keyframes slider-progress {
          from { width: 0%; }
          to { width: 100%; }
        }
      `}</style>
    </section>
  );
}
